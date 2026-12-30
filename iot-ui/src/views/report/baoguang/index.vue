<template>
  <div class="baoguang-report">
    <!-- 顶部操作条（打印时不显示） -->
    <div class="rpt-toolbar no-print">
      <el-button type="primary" size="small" icon="el-icon-download" @click="exportExcel">导出 Excel</el-button>
      <el-button size="small" icon="el-icon-printer" @click="printPage">打印</el-button>
    </div>

    <!-- ══════════ 报表主体 ══════════ -->
    <div class="rpt-paper" id="baoguangPaper">
      <h1 class="rpt-title">生产工艺单</h1>

      <!-- 单据头 -->
      <table class="rpt rpt-head">
        <tbody>
          <tr>
            <th>产品名称</th><td>{{ header.productName }}</td>
            <th>生产量</th><td>{{ header.output }}</td>
            <th>生产日期</th><td>{{ header.produceDate }}</td>
            <th>生产用时</th><td>{{ header.duration }}</td>
          </tr>
          <tr>
            <th>生产批号</th><td>{{ header.batchNo }}</td>
            <th>生产线</th><td>{{ header.line }}</td>
            <th>开始生产时间</th><td>{{ header.startTime }}</td>
            <th>填单人</th><td>{{ header.filler }}</td>
          </tr>
          <tr>
            <th>备注</th><td colspan="7">{{ header.remark }}</td>
          </tr>
        </tbody>
      </table>

      <!-- 子表一：物料投料 -->
      <table class="rpt">
        <thead>
          <tr>
            <th v-for="c in materials.columns" :key="c">{{ c }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(row, i) in materials.rows" :key="'m' + i">
            <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
          </tr>
          <!-- 数据来源说明行（样例稿里用灰色斜体区分，导出 Excel 时也会带上） -->
          <tr v-for="(row, i) in materials.sources" :key="'ms' + i" class="rpt-source">
            <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
          </tr>
        </tbody>
      </table>

      <!-- 子表二：研磨去向 -->
      <table class="rpt">
        <thead>
          <tr><th v-for="c in grinding.columns" :key="c">{{ c }}</th></tr>
        </thead>
        <tbody>
          <tr v-for="(row, i) in grinding.rows" :key="'g' + i">
            <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
          </tr>
          <tr v-for="(row, i) in grinding.sources" :key="'gs' + i" class="rpt-source">
            <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
          </tr>
        </tbody>
      </table>

      <!-- 子表三：真空罐 -->
      <table class="rpt">
        <thead>
          <tr>
            <th>真空罐编号</th>
            <td :colspan="vacuum.columns.length - 1" class="rpt-span-left">{{ vacuum.tankNo }}</td>
          </tr>
          <tr><th v-for="c in vacuum.columns" :key="c">{{ c }}</th></tr>
        </thead>
        <tbody>
          <tr v-for="(row, i) in vacuum.rows" :key="'v' + i">
            <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
          </tr>
          <tr v-for="(row, i) in vacuum.sources" :key="'vs' + i" class="rpt-source">
            <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
          </tr>
        </tbody>
      </table>

      <!-- 子表四：真空罐调整记录 -->
      <table class="rpt">
        <thead>
          <tr><th v-for="c in vacuumAdjust.columns" :key="c">{{ c }}</th></tr>
        </thead>
        <tbody>
          <tr v-for="(row, i) in vacuumAdjust.rows" :key="'va' + i">
            <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
          </tr>
          <tr v-for="(row, i) in vacuumAdjust.sources" :key="'vas' + i" class="rpt-source">
            <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
          </tr>
        </tbody>
      </table>

      <!-- 子表五：灌装机 -->
      <table class="rpt">
        <thead>
          <tr>
            <th>灌装机编号</th>
            <td :colspan="filling.columns.length - 1" class="rpt-span-left">{{ filling.machineNo }}</td>
          </tr>
          <tr><th v-for="c in filling.columns" :key="c">{{ c }}</th></tr>
        </thead>
        <tbody>
          <tr v-for="(row, i) in filling.rows" :key="'f' + i">
            <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
          </tr>
          <tr v-for="(row, i) in filling.sources" :key="'fs' + i" class="rpt-source">
            <td v-for="(cell, j) in row" :key="j">{{ cell }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script>
import FileSaver from 'file-saver'
import * as XLSX from 'xlsx'

/**
 * 宝光「生产工艺单」报表 —— 版式样板
 *
 * 【当前阶段】只还原 Excel「总表」sheet 的版式，不对接真实数据。
 *   · 表头、列顺序、合并单元格、数据来源说明行，全部照搬 xls
 *   · 数据用 xls 里的示例值，方便对照版式
 *   · 「导出 Excel」用项目已有的 xlsx(SheetJS) + file-saver，不需要后端
 *
 * 【数据来源说明行】
 *   样例稿里每张子表下面那几行（"提取 / 输入 / 系统加料采集 / 10分钟提取一次"）
 *   不是数据，是字段的数据来源说明。这里保留并用灰色斜体区分，
 *   这样和原始单据一一对应；将来接真实数据时可以按需去掉。
 */
export default {
  name: 'BaoguangReport',
  data() {
    return {
      // ── 单据头 ──
      header: {
        productName: 'BYD焊缝胶',
        output: '1000KG',
        produceDate: '2026-08-24',
        duration: '100min',
        batchNo: '2026082401',
        line: '1#生产线',
        startTime: '',
        filler: '',
        remark: ''
      },

      // ── 子表一：物料投料 ──
      materials: {
        columns: ['序号', '物料代码', '工艺代码', '物料名称', '计划量\nKG/rpm', '实际量\nKG/rpm',
                  '物料批号', '工艺说明', '温度', '开始时间', '完成时间', '操作员'],
        rows: [
          ['1', '0206017', '', 'CBK-6016', '100', '100', '20260824001', '稀料加入', '30.05', '', '', '张三']
        ],
        sources: [
          ['', '', '', '', '', '系统加料采集', '系统加料采集', '', '每步开始时提取一个温度', '提取', '提取', '提取'],
          ['', '', '', '', '', '人工投料输入', '输入', '', '', '', '', '']
        ]
      },

      // ── 子表二：研磨去向 ──
      grinding: {
        columns: ['研磨去向', '生产批号', '研磨开始时间', '研磨完成时间', '温度', '超温报警次数', '超温停机次数'],
        rows: [],
        sources: [
          ['提取', '输入', '提取', '提取', '提取', '提取', '提取'],
          ['', '', '', '', '温度采集显示规则', '', ''],
          ['', '', '', '', '10分钟提取一次', '', '']
        ]
      },

      // ── 子表三：真空罐 ──
      vacuum: {
        tankNo: '1#',
        columns: ['开始时间', '生产批号', '材料名称', '目标量', '实际量', '操作员'],
        rows: [],
        sources: [
          ['提取', '提取', 'DINP', '录入', '采集', '']
        ]
      },

      // ── 子表四：真空罐调整记录 ──
      vacuumAdjust: {
        columns: ['序号', '开始时间', '结束时间', '真空罐号', '抽真空时间', '调整次数',
                  '超温报警次数', '超温停机次数', '真空超限预警次数', '真空超限停机次数'],
        rows: [
          ['1', '提取', '提取', '提取', '提取', '提取', '提取', '提取', '提取', '提取']
        ],
        sources: []
      },

      // ── 子表五：灌装机 ──
      filling: {
        machineNo: '1#',
        columns: ['操作时间', '真空罐号', '真空罐生产批号', '罐装出厂批号', '目标量', '实际量', '罐装压力', '超压报警停机次数'],
        rows: [],
        sources: [
          ['', '提取真空罐录入的批号', '输入、提取', '', '', '提取规则？', '', '']
        ]
      }
    }
  },
  methods: {
    /** 打印（只打报表主体，工具栏靠 @media print 隐藏） */
    printPage() {
      window.print()
    },

    /**
     * 导出 Excel。
     * 用 SheetJS 从【同一份数据】拼出一张 sheet，保证"页面长什么样、导出就长什么样"。
     * 合并单元格（标题跨 8 列、真空罐编号、灌装机编号）用 !merges 声明。
     */
    exportExcel() {
      const aoa = []
      const merges = []

      // 标题
      aoa.push(['生产工艺单'])
      merges.push({ s: { r: 0, c: 0 }, e: { r: 0, c: 7 } })

      // 单据头
      aoa.push(['产品名称', this.header.productName, '生产量', this.header.output,
                '生产日期', this.header.produceDate, '生产用时', this.header.duration])
      aoa.push(['生产批号', this.header.batchNo, '生产线', this.header.line,
                '开始生产时间', this.header.startTime, '填单人', this.header.filler])
      aoa.push(['备注', this.header.remark])
      merges.push({ s: { r: 3, c: 1 }, e: { r: 3, c: 7 } })

      // 子表一
      aoa.push([])
      aoa.push(this.materials.columns.map(c => String(c).replace(/\n/g, '')))
      this.materials.rows.forEach(r => aoa.push(r))
      this.materials.sources.forEach(r => aoa.push(r))

      // 子表二
      aoa.push([])
      aoa.push(this.grinding.columns)
      this.grinding.rows.forEach(r => aoa.push(r))
      this.grinding.sources.forEach(r => aoa.push(r))

      // 子表三
      aoa.push([])
      const vHead = ['真空罐编号', this.vacuum.tankNo]
      aoa.push(vHead)
      const vRowIdx = aoa.length - 1
      merges.push({ s: { r: vRowIdx, c: 1 }, e: { r: vRowIdx, c: this.vacuum.columns.length - 1 } })
      aoa.push(this.vacuum.columns)
      this.vacuum.rows.forEach(r => aoa.push(r))
      this.vacuum.sources.forEach(r => aoa.push(r))

      // 子表四
      aoa.push([])
      aoa.push(this.vacuumAdjust.columns)
      this.vacuumAdjust.rows.forEach(r => aoa.push(r))
      this.vacuumAdjust.sources.forEach(r => aoa.push(r))

      // 子表五
      aoa.push([])
      const fHead = ['灌装机编号', this.filling.machineNo]
      aoa.push(fHead)
      const fRowIdx = aoa.length - 1
      merges.push({ s: { r: fRowIdx, c: 1 }, e: { r: fRowIdx, c: this.filling.columns.length - 1 } })
      aoa.push(this.filling.columns)
      this.filling.rows.forEach(r => aoa.push(r))
      this.filling.sources.forEach(r => aoa.push(r))

      const ws = XLSX.utils.aoa_to_sheet(aoa)
      ws['!merges'] = merges
      // 列宽：给一个够用的默认值，避免导出后挤成一团
      ws['!cols'] = new Array(12).fill({ wch: 14 })

      const wb = XLSX.utils.book_new()
      XLSX.utils.book_append_sheet(wb, ws, '总表')

      const buf = XLSX.write(wb, { bookType: 'xlsx', type: 'array' })
      FileSaver.saveAs(new Blob([buf], { type: 'application/octet-stream' }), '生产工艺单.xlsx')
    }
  }
}
</script>

<style lang="scss" scoped>
.baoguang-report {
  padding: 12px;
  background: #f5f6f8;
  min-height: 100%;
}

.rpt-toolbar {
  margin: 0 0 12px;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 纸张 */
.rpt-paper {
  margin: 0;
  padding: 18px 20px 22px;
  background: #fff;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.06);
  border-radius: 3px;
}

.rpt-title {
  margin: 0 0 12px;
  text-align: center;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 2px;
}

/* 表格通用：细边框、贴紧、可换行 */
.rpt {
  width: 100%;
  border-collapse: collapse;
  margin-bottom: 10px;
  table-layout: fixed;

  th, td {
    border: 1px solid #333;
    padding: 4px 7px;
    font-size: 12px;
    line-height: 1.45;
    text-align: center;
    word-break: break-all;
    white-space: pre-line;   /* 表头里用 \n 换行（如「计划量 KG/rpm」） */
    vertical-align: middle;
  }

  th {
    background: #f0f2f5;
    font-weight: 600;
  }
}

/* 单据头：字段名一列灰底，值一列白底 */
.rpt-head {
  th {
    width: 11%;
    white-space: nowrap;
  }
  td {
    width: 14%;
    text-align: left;
  }
}

/* 「真空罐编号 1#」这种左侧标签 + 右侧跨列 */
.rpt-span-left {
  text-align: left;
}

/* 数据来源说明行：灰色斜体，和真实数据区分开 */
.rpt-source td {
  color: #999;
  font-style: italic;
  font-size: 11px;
  padding-top: 3px;
  padding-bottom: 3px;
}

/* ── 打印样式 ── */
@media print {
  .no-print {
    display: none !important;
  }
  .baoguang-report {
    padding: 0;
    background: #fff;
  }
  .rpt-paper {
    max-width: none;
    margin: 0;
    padding: 0;
    box-shadow: none;
    border-radius: 0;
  }
  .rpt {
    page-break-inside: auto;
    th, td {
      border-color: #000;
    }
  }
  tr {
    page-break-inside: avoid;
  }
}
</style>
