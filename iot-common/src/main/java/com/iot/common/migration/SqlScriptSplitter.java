package com.iot.common.migration;

import java.util.ArrayList;
import java.util.List;

/**
 * SQL 脚本语句切分器。
 *
 * <p>按分号切分时同时识别单引号、双引号、反引号与三种注释，
 * 避免脚本中的 JSON 字符串、注释或 stored 语句里的分号造成误切。
 * 主库迁移与租户初始化共用同一份实现，不再各自维护一套解析逻辑。</p>
 */
public final class SqlScriptSplitter
{
    private SqlScriptSplitter()
    {
    }

    /**
     * 把整段脚本切分为可逐条执行的语句列表，注释被剔除，空语句被丢弃。
     *
     * @param script 脚本文本
     * @return 语句列表，顺序与脚本一致
     */
    public static List<String> split(String script)
    {
        List<String> statements = new ArrayList<String>();
        if (script == null || script.isEmpty())
        {
            return statements;
        }
        StringBuilder current = new StringBuilder();
        boolean singleQuote = false;
        boolean doubleQuote = false;
        boolean backtick = false;
        boolean lineComment = false;
        boolean blockComment = false;

        for (int i = 0; i < script.length(); i++)
        {
            char c = script.charAt(i);
            char next = i + 1 < script.length() ? script.charAt(i + 1) : '\0';

            if (lineComment)
            {
                if (c == '\n')
                {
                    lineComment = false;
                    current.append(c);
                }
                continue;
            }
            if (blockComment)
            {
                if (c == '*' && next == '/')
                {
                    blockComment = false;
                    i++;
                }
                continue;
            }
            if (!singleQuote && !doubleQuote && !backtick)
            {
                if ((c == '-' && next == '-') || c == '#')
                {
                    lineComment = true;
                    i += c == '-' ? 1 : 0;
                    continue;
                }
                if (c == '/' && next == '*')
                {
                    blockComment = true;
                    i++;
                    continue;
                }
            }
            if (c == '\'' && !doubleQuote && !backtick && !isEscaped(script, i))
            {
                singleQuote = !singleQuote;
            }
            else if (c == '"' && !singleQuote && !backtick && !isEscaped(script, i))
            {
                doubleQuote = !doubleQuote;
            }
            else if (c == '`' && !singleQuote && !doubleQuote)
            {
                backtick = !backtick;
            }
            if (c == ';' && !singleQuote && !doubleQuote && !backtick)
            {
                addStatement(statements, current);
                continue;
            }
            current.append(c);
        }
        addStatement(statements, current);
        return statements;
    }

    private static void addStatement(List<String> statements, StringBuilder current)
    {
        String sql = current.toString().trim();
        if (!sql.isEmpty())
        {
            statements.add(sql);
        }
        current.setLength(0);
    }

    private static boolean isEscaped(String value, int index)
    {
        int slashes = 0;
        for (int i = index - 1; i >= 0 && value.charAt(i) == '\\'; i--)
        {
            slashes++;
        }
        return slashes % 2 == 1;
    }
}
