<template>
  <div class="compare-menu-container">
    <el-card class="menu-card">
      <template #header>
        <div class="card-header">
          <span>文档比对</span>
          <el-tag type="info">多格式支持</el-tag>
        </div>
      </template>

      <div class="menu-grid">
        <!-- Word 比对 -->
        <div class="menu-item" @click="goToCompare('word')">
          <div class="icon-wrapper word-icon">
            <i class="el-icon-document"></i>
          </div>
          <h3>Word 比对</h3>
          <p>支持 .docx, .doc 格式</p>
          <div class="features">
            <el-tag size="small">段落级对齐</el-tag>
            <el-tag size="small">词级差异</el-tag>
          </div>
        </div>

        <!-- Excel 比对 -->
        <div class="menu-item" @click="goToCompare('excel')">
          <div class="icon-wrapper excel-icon">
            <i class="el-icon-s-grid"></i>
          </div>
          <h3>Excel 比对</h3>
          <p>支持 .xlsx, .xls 格式</p>
          <div class="features">
            <el-tag size="small">Sheet级对齐</el-tag>
            <el-tag size="small">单元格级差异</el-tag>
          </div>
        </div>

        <!-- PDF 比对 -->
        <div class="menu-item" @click="goToCompare('pdf')">
          <div class="icon-wrapper pdf-icon">
            <i class="el-icon-document-copy"></i>
          </div>
          <h3>PDF 比对</h3>
          <p>支持 .pdf 格式</p>
          <div class="features">
            <el-tag size="small">页面级对齐</el-tag>
            <el-tag size="small">文本差异</el-tag>
          </div>
        </div>

        <!-- 混合比对 -->
        <div class="menu-item mixed" @click="goToCompare('mixed')">
          <div class="icon-wrapper mixed-icon">
            <i class="el-icon-files"></i>
          </div>
          <h3>混合比对</h3>
          <p>支持任意格式混合</p>
          <div class="features">
            <el-tag size="small" type="warning">转PDF比对</el-tag>
            <el-tag size="small">跨格式比较</el-tag>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 最近比对任务 -->
    <el-card class="recent-tasks">
      <template #header>
        <div class="card-header">
          <span>最近比对</span>
          <el-button type="text" @click="viewAllTasks">查看全部</el-button>
        </div>
      </template>

      <el-table :data="recentTasks" style="width: 100%">
        <el-table-column prop="docType" label="类型" width="80">
          <template #default="scope">
            <el-tag :type="getDocTypeTagType(scope.row.docType)">
              {{ getDocTypeName(scope.row.docType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fileAName" label="文档A" show-overflow-tooltip />
        <el-table-column prop="fileBName" label="文档B" show-overflow-tooltip />
        <el-table-column prop="similarity" label="相似度" width="100">
          <template #default="scope">
            <el-progress
              :percentage="scope.row.similarity * 100"
              :color="getSimilarityColor(scope.row.similarity)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="scope">
            <el-tag :type="getStatusTagType(scope.row.status)">
              {{ getStatusName(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="150" />
        <el-table-column label="操作" width="100">
          <template #default="scope">
            <el-button
              type="text"
              size="small"
              @click="viewResult(scope.row)"
              :disabled="scope.row.status !== 'completed'"
            >
              查看结果
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getRecentCompareTasks } from '@/api/compare'

const router = useRouter()

const recentTasks = ref([])

// 跳转到比对页面
const goToCompare = (type) => {
  router.push({
    name: 'CompareDetail',
    params: { type }
  })
}

// 查看全部任务
const viewAllTasks = () => {
  router.push({ name: 'TaskList' })
}

// 查看比对结果
const viewResult = (task) => {
  if (task.status === 'completed') {
    window.open(task.resultUrl, '_blank')
  } else {
    ElMessage.warning('任务尚未完成')
  }
}

// 获取最近任务
const loadRecentTasks = async () => {
  try {
    const res = await getRecentCompareTasks({ limit: 5 })
    recentTasks.value = res.data || []
  } catch (error) {
    console.error('加载最近任务失败:', error)
  }
}

// 辅助方法
const getDocTypeName = (type) => {
  const map = {
    word: 'Word',
    excel: 'Excel',
    pdf: 'PDF',
    mixed: '混合'
  }
  return map[type] || type
}

const getDocTypeTagType = (type) => {
  const map = {
    word: 'primary',
    excel: 'success',
    pdf: 'warning',
    mixed: 'danger'
  }
  return map[type] || 'info'
}

const getSimilarityColor = (similarity) => {
  if (similarity >= 0.8) return '#67C23A'
  if (similarity >= 0.5) return '#E6A23C'
  return '#F56C6C'
}

const getStatusName = (status) => {
  const map = {
    pending: '待处理',
    processing: '处理中',
    completed: '已完成',
    failed: '失败'
  }
  return map[status] || status
}

const getStatusTagType = (status) => {
  const map = {
    pending: 'info',
    processing: 'warning',
    completed: 'success',
    failed: 'danger'
  }
  return map[status] || 'info'
}

onMounted(() => {
  loadRecentTasks()
})
</script>

<style scoped>
.compare-menu-container {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.menu-card {
  margin-bottom: 20px;
}

.menu-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 20px;
  margin-top: 20px;
}

.menu-item {
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  padding: 24px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s;
  background: white;
}

.menu-item:hover {
  border-color: #409EFF;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2);
  transform: translateY(-2px);
}

.menu-item.mixed {
  border-color: #F56C6C;
}

.menu-item.mixed:hover {
  border-color: #F56C6C;
  box-shadow: 0 4px 12px rgba(245, 108, 108, 0.2);
}

.icon-wrapper {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
  font-size: 32px;
  color: white;
}

.word-icon {
  background: linear-gradient(135deg, #2196F3, #1976D2);
}

.excel-icon {
  background: linear-gradient(135deg, #4CAF50, #388E3C);
}

.pdf-icon {
  background: linear-gradient(135deg, #FF9800, #F57C00);
}

.mixed-icon {
  background: linear-gradient(135deg, #F44336, #D32F2F);
}

.menu-item h3 {
  margin: 0 0 8px;
  font-size: 18px;
  font-weight: 600;
}

.menu-item p {
  margin: 0 0 12px;
  color: #666;
  font-size: 14px;
}

.features {
  display: flex;
  gap: 8px;
  justify-content: center;
  flex-wrap: wrap;
}

.recent-tasks {
  margin-top: 20px;
}
</style>
