<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-head">
          <span>反馈管理</span>
          <el-button size="small" :disabled="!list.length" @click="exportCsv">导出 CSV</el-button>
        </div>
      </template>

      <!-- 筛选 -->
      <div class="filters">
        <el-select v-model="filters.page" placeholder="全部项目" clearable style="width: 180px" @change="reload">
          <el-option v-for="p in pageOptions" :key="p.value" :label="p.label" :value="p.value" />
        </el-select>
        <el-select v-model="filters.type" placeholder="全部类型" clearable style="width: 140px" @change="reload">
          <el-option label="问题反馈" value="issue" />
          <el-option label="功能建议" value="feature" />
          <el-option label="使用疑问" value="question" />
          <el-option label="其他" value="other" />
        </el-select>
        <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 130px" @change="reload">
          <el-option label="待处理" :value="0" />
          <el-option label="已处理" :value="1" />
        </el-select>
        <span class="total">共 {{ total }} 条</span>
      </div>

      <el-table :data="list" stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="项目" width="170" show-overflow-tooltip>
          <template #default="s">{{ projName(s.row.page) }}</template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="s">{{ s.row.typeLabel }}</template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column prop="createTime" label="提交时间" width="150" />
        <el-table-column label="状态" width="95">
          <template #default="s">
            <el-tag :type="s.row.status === 1 ? 'success' : 'warning'" size="small">
              {{ s.row.status === 1 ? '已处理' : '待处理' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="s">
            <div class="ops">
              <el-button size="small" @click="openDetail(s.row)">详情</el-button>
              <el-button size="small" type="primary" plain @click="toggleStatus(s.row)">
                {{ s.row.status === 1 ? '标待处理' : '标已处理' }}
              </el-button>
              <el-button size="small" type="danger" plain @click="handleDelete(s.row.id)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        style="margin-top: 16px"
        @change="loadData"
      />
    </el-card>

    <!-- 详情抽屉：长文本用 drawer 比 dialog 舒服 -->
    <el-drawer v-model="drawer" title="反馈详情" size="520px">
      <div v-if="current" class="detail">
        <div class="d-row"><span class="d-key">项目</span><span>{{ projName(current.page) }}</span></div>
        <div class="d-row"><span class="d-key">类型</span><span>{{ current.typeLabel }}</span></div>
        <div class="d-row"><span class="d-key">状态</span>
          <el-tag :type="current.status === 1 ? 'success' : 'warning'" size="small">
            {{ current.status === 1 ? '已处理' : '待处理' }}
          </el-tag>
        </div>
        <div class="d-row"><span class="d-key">时间</span><span>{{ current.createTime }}</span></div>
        <div class="d-row"><span class="d-key">标题</span><span>{{ current.title }}</span></div>

        <div class="d-block">
          <span class="d-key">详细描述</span>
          <!-- ⚠️ 必须用插值，不能用 v-html：内容是匿名访客写的，v-html 等于开放 XSS -->
          <pre class="d-content">{{ current.content }}</pre>
        </div>

        <div class="d-block">
          <span class="d-key">联系方式</span>
          <div v-if="current.contact" class="d-contact">
            <code>{{ current.contact }}</code>
            <el-button size="small" text type="primary" @click="copyContact">复制</el-button>
          </div>
          <p v-else class="d-empty">未留联系方式</p>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getFeedbackList, updateFeedbackStatus, deleteFeedback } from '../../api/feedback'
import { useAdminStore } from '../../store/admin'
import { ElMessage, ElMessageBox } from 'element-plus'

const adminStore = useAdminStore()

// 项目 slug → 显示名。与 portfolio-sites/feedback/index.html 的 PROJECTS 插槽保持一致，
// 新增项目时两边都要加（后台只影响显示，漏加不会报错，会显示原始 slug）。
const PAGE_LABELS = {
  default: '（默认）',
  'personal-site': '个人网站',
  bigscreen: 'AI 数据大屏工作流',
  'video-notes': 'B 站视频图文笔记流水线',
  'bill-bookkeeper': 'AI 辅助记账工具',
  'cloud-ops': 'CloudOps MCP Server',
  'h5-qr-scanner': 'H5 扫码方案库',
  campusbuzz: 'BeeBeeCampus'
}

const pageOptions = Object.keys(PAGE_LABELS).map((v) => ({ value: v, label: PAGE_LABELS[v] }))

const projName = (slug) => PAGE_LABELS[slug] || slug || '未知'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const filters = ref({ page: '', type: '', status: '' })
const query = ref({ page: 1, size: 10 })

const drawer = ref(false)
const current = ref(null)

const loadData = async () => {
  loading.value = true
  try {
    const res = await getFeedbackList(buildParams(query.value.page, query.value.size))
    list.value = res.data.list
    total.value = res.data.total
  } finally {
    loading.value = false
  }
  // 标记已处理 / 删除后角标要立刻跟着变，不能等下次进后台
  adminStore.refreshPendingCount()
}

/**
 * 项目筛选后端参数名是 pageSlug（不是 page）——page 已被 PageQuery 当作页码占用，
 * 同名会让筛选静默失效。
 */
const buildParams = (page, size) => {
  const params = { page, size }
  if (filters.value.page) params.pageSlug = filters.value.page
  if (filters.value.type) params.type = filters.value.type
  if (filters.value.status !== '' && filters.value.status !== null) params.status = filters.value.status
  return params
}

const reload = () => {
  query.value.page = 1
  loadData()
}

const openDetail = (row) => {
  current.value = row
  drawer.value = true
}

const toggleStatus = async (row) => {
  const next = row.status === 1 ? 0 : 1
  await updateFeedbackStatus(row.id, next)
  ElMessage.success(next === 1 ? '已标记为已处理' : '已改回待处理')
  loadData()
}

const handleDelete = (id) => {
  ElMessageBox.confirm('删除后不可恢复，确认删除这条反馈？', '提示', { type: 'warning' })
    .then(async () => {
      await deleteFeedback(id)
      ElMessage.success('已删除')
      loadData()
    })
    .catch(() => {})
}

const copyContact = async () => {
  try {
    await navigator.clipboard.writeText(current.value.contact)
    ElMessage.success('已复制')
  } catch {
    ElMessage.warning('复制失败，请手动选中')
  }
}

/**
 * 导出当前筛选下的全量（不是当前页）为 CSV。
 * 前端拼 CSV 而非新增后端接口：反馈量小，省一个接口和一次发版。
 * 加 \ufeff BOM 否则 Excel 打开中文乱码 —— 这是最常见的坑。
 */
const exportCsv = async () => {
  // 一次性拉全量：size 上限 50，故按 50 分页拉完
  const rows = []
  let p = 1
  for (;;) {
    const res = await getFeedbackList(buildParams(p, 50))
    rows.push(...res.data.list)
    if (rows.length >= res.data.total || !res.data.list.length) break
    p += 1
  }

  const esc = (v) => {
    const s = v == null ? '' : String(v)
    return /[",\n\r]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s
  }
  const header = ['ID', '项目', '类型', '标题', '详细描述', '联系方式', '状态', '提交时间']
  const lines = [header.join(',')]
  rows.forEach((r) => {
    lines.push([
      r.id, projName(r.page), r.typeLabel, r.title, r.content,
      r.contact || '', r.status === 1 ? '已处理' : '待处理', r.createTime
    ].map(esc).join(','))
  })

  const blob = new Blob(['\ufeff' + lines.join('\r\n')], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `feedback-${new Date().toISOString().slice(0, 10)}.csv`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success(`已导出 ${rows.length} 条`)
}

onMounted(loadData)
</script>

<style scoped>
.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.filters {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.total {
  font-size: 13px;
  color: #909399;
}
/* 操作列：一行排完不折行；统一描边样式，删除不再用实心红抢视觉 */
.ops {
  display: flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}
.ops :deep(.el-button) {
  margin-left: 0;
}
.detail {
  font-size: 14px;
}
.d-row {
  display: flex;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px solid #f0f0f0;
}
.d-key {
  color: #909399;
  width: 80px;
  flex: none;
  font-size: 13px;
}
.d-block {
  padding: 14px 0;
  border-bottom: 1px solid #f0f0f0;
}
.d-content {
  margin: 8px 0 0;
  white-space: pre-wrap;
  word-break: break-word;
  font-family: inherit;
  font-size: 14px;
  line-height: 1.7;
  background: #fafafa;
  border-radius: 6px;
  padding: 12px;
}
.d-contact {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
}
.d-empty {
  color: #c0c4cc;
  font-size: 13px;
  margin: 8px 0 0;
}
</style>
