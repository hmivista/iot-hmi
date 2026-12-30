package com.iot.common.migration;

import com.iot.common.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 迁移脚本加载器。
 *
 * <p>支持 classpath（随 jar 发布）与 file（现场紧急修补，无需重新打包）两种位置，
 * 目录不存在时返回空列表而不是报错——新部署包的脚本目录可能为空。</p>
 */
@Component
public class SqlScriptLoader
{
    private static final Logger log = LoggerFactory.getLogger(SqlScriptLoader.class);

    /** 只接受 V + 8 位日期 + 下划线 + 2 位序号 + 双下划线 + 描述。 */
    private static final Pattern FILE_PATTERN = Pattern.compile("^V(\\d{8}_\\d{2})__(.+)\\.sql$");

    /** 脚本首部声明，表示文件内含删列/改表等破坏性语句，需要归档后才允许执行。 */
    private static final String ARCHIVE_MARKER = "@archive";

    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    /**
     * 加载并排序指定位置下的全部脚本。
     *
     * @param location classpath:xxx 或 file:xxx
     * @return 按版本号升序排列的脚本；目录不存在或没有脚本时返回空列表
     */
    public List<SqlScript> load(String location)
    {
        List<SqlScript> scripts = new ArrayList<SqlScript>();
        if (location == null || location.trim().isEmpty())
        {
            return scripts;
        }
        String target = location.trim();
        try
        {
            if (target.startsWith("file:"))
            {
                loadFromFile(target.substring("file:".length()), scripts);
            }
            else
            {
                loadFromClasspath(stripClasspathPrefix(target), scripts);
            }
        }
        catch (IOException e)
        {
            throw new ServiceException("读取迁移脚本失败：" + location + "，" + e.getMessage());
        }
        Collections.sort(scripts, new Comparator<SqlScript>()
        {
            @Override
            public int compare(SqlScript left, SqlScript right)
            {
                return left.getVersion().compareTo(right.getVersion());
            }
        });
        validateUnique(scripts);
        log.info("[schema-migration] 脚本加载完成：location={}, count={}", location, scripts.size());
        return scripts;
    }

    private void loadFromClasspath(String path, List<SqlScript> scripts) throws IOException
    {
        String pattern = "classpath*:" + path + "/V*.sql";
        Resource[] resources = resolver.getResources(pattern);
        for (Resource resource : resources)
        {
            String fileName = resource.getFilename();
            if (fileName == null || !FILE_PATTERN.matcher(fileName).matches())
            {
                continue;
            }
            try (InputStream input = resource.getInputStream())
            {
                add(scripts, fileName, StreamUtils.copyToString(input, StandardCharsets.UTF_8));
            }
        }
    }

    private void loadFromFile(String dir, List<SqlScript> scripts) throws IOException
    {
        Path root = Paths.get(dir);
        if (!Files.isDirectory(root))
        {
            log.info("[schema-migration] 外置脚本目录不存在，按无脚本处理：{}", root);
            return;
        }
        try (Stream<Path> stream = Files.list(root))
        {
            List<Path> files = new ArrayList<Path>();
            stream.filter(Files::isRegularFile)
                  .filter(path -> FILE_PATTERN.matcher(path.getFileName().toString()).matches())
                  .forEach(files::add);
            for (Path file : files)
            {
                String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                add(scripts, file.getFileName().toString(), content);
            }
        }
    }

    private void add(List<SqlScript> scripts, String fileName, String content)
    {
        Matcher matcher = FILE_PATTERN.matcher(fileName);
        if (!matcher.matches())
        {
            return;
        }
        List<String> statements = SqlScriptSplitter.split(content);
        if (statements.isEmpty())
        {
            log.warn("[schema-migration] 脚本没有可执行语句，已忽略：{}", fileName);
            return;
        }
        boolean archiveDeclared = content.contains(ARCHIVE_MARKER);
        scripts.add(new SqlScript(matcher.group(1), matcher.group(2), fileName, md5(content), statements,
                archiveDeclared));
    }

    private void validateUnique(List<SqlScript> scripts)
    {
        Set<String> versions = new HashSet<String>();
        for (SqlScript script : scripts)
        {
            if (!versions.add(script.getVersion()))
            {
                throw new ServiceException("迁移脚本版本号重复：" + script.getVersion()
                        + "，同一批脚本内版本号必须唯一");
            }
        }
    }

    private String stripClasspathPrefix(String location)
    {
        if (location.startsWith("classpath*:"))
        {
            return location.substring("classpath*:".length());
        }
        if (location.startsWith("classpath:"))
        {
            return location.substring("classpath:".length());
        }
        return location;
    }

    private String md5(String content)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(bytes.length * 2);
            for (byte value : bytes)
            {
                String hex = Integer.toHexString(value & 0xFF);
                if (hex.length() == 1)
                {
                    builder.append('0');
                }
                builder.append(hex);
            }
            return builder.toString();
        }
        catch (Exception e)
        {
            throw new ServiceException("计算脚本摘要失败：" + e.getMessage());
        }
    }
}
