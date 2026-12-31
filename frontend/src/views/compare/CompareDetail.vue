<template>
  <div class="compare-detail-container">
    <!-- 头部导航 -->
    <el-page-header @back="goBack" :title="`${compareTypeDisplayName} 比对`">
      <template #content>
        <div class="header-content">
          <el-tag :type="getTagType(compareType)">{{ compareTypeDisplayName }}</el-tag>
          <span class="subtitle">{{ getSubtitle() }}</span>
        </div>
      </template>
    </el-page-header>

    <!-- 文件上传区域 -->
    <el-card class="upload-card">
      <div class="upload-section">
        <!-- 文档A -->
        <div class="upload-pane">
          <h3>文档 A</h3>
          <el-upload
            drag
            :action="uploadUrl"
            :accept="acceptFormats"
            :on-success="(response, file) => handleUploadSuccess(response, file, 'A')"
            :on-error="handleUploadError"
            :before-upload="(file) => beforeUpload(file, 'A')"
            :file-list="fileListA"
            :on-remove="(file) => handleRemove(file, 'A')"
          >
            <i class="el-icon-upload"></i>
            <div class="el-upload__text">
              拖拽文件到此处或<em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                支持{{ acceptFormats }}格式，文件大小不超过 200MB
              </div>
            </template>
          </el-upload>
        </div>

        <!-- 比对选项 -->
        <div class="options-pane">
          <h3>比对选项</h3>
          <el-form :model="compareOptions" label-width="120px">
            <el-form-item label="忽略空格">
              <el-switch v-model="compareOptions.ignoreSpaces" />
              <span class="option-desc">忽略文本中的空格差异</span>
            </el-form-item>

            <el-form-item label="忽略大小写">
              <el-switch v-model="compareOptions.ignoreCase" />
              <span class="option-desc">忽略大小写差异</span>
            </el-form-item>

            <el-form-item label="合并变更">
              <el-switch v-model="compareOptions.combineChanges" />
              <span class="option-desc">合并连续的差异变更</span>
            </el-form-item>

            <el-form-item label="相似度阈值">
              <el-slider
                v-model="compareOptions.similarityThreshold"
                :min="0"
                :max="1"
                :step="0.05"
                :marks="{ 0.6: '60%', 0.8: '80%', 0.95: '95%' }"
              />
            </el-form-item>

            <el-form-item>
              <el-button
                type="primary"
                size="large"
                @click="startCompare"
                :loading="comparing"
                :disabled="!canStartCompare"
              >
                <i class="el-icon-cpu"></i>
                开始比对
              </el-button>

              <el-button
                v-if="taskId"
                type="success"
                size="large"
                @click="viewResult"
                :disabled="!taskCompleted"
              >
                <i class="el-icon-view"></i>
                查看结果
              </el-button>
            </el-form-item>
          </el-form>
        </div>

        <!-- 文档B -->
        <div class="upload-pane">
          <h3>文档 B</h3>
          <el-upload
            drag
            :action="uploadUrl"
            :accept="acceptFormats"
            :on-success="(response, file) => handleUploadSuccess(response, file, 'B')"
            :on-error="handleUploadError"
            :before-upload="(file) => beforeUpload(file, 'B')"
            :file-list="fileListB"
            :on-remove="(file) => handleRemove(file, 'B')"
          >
            <i class="el-icon-upload"></i>
            <div class="el-upload__text">
              拖拽文件到此处或<em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                支持{{ acceptFormats }}格式，文件大小不超过 200MB
              </div>
            </template>
          </el-upload>
        </div>
      </div>
    </el-card>

    <!-- 比对进度 -->
    <el-card v-if="taskId" class="progress-card">
      <template #header>
        <div class="card-header">
          <span>比对进度</span>
          <el-tag :type="getStatusTagType(taskStatus)">
            {{ getStatusText(taskStatus) }}
          </el-tag>
        </div>
      </template>

      <el-steps :active="getProgressStep()" finish-status="success">
        <el-step title="文件上传" :description="uploadedFilesDesc" />
        <el-step title="文档分析" :description="analyzingDesc" />
        <el-step title="差异计算" :description="computingDesc" />
        <el-step title="结果生成" :description="generatingDesc" />
      </el-steps>

      <div v-if="taskStatus === 'processing'" class="progress-info">
        <el-progress :percentage="progress" :status="progressStatus" />
        <p>{{ progressMessage }}</p>
      </div>

      <div v-if="taskStatus === 'completed'" class="result-summary">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="相似度">
            <el-tag :type="getSimilarityTagType(resultSimilarity)">
              {{ (resultSimilarity * 100).toFixed(1) }}%
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="差异数量">
            {{ diffCount }} 处
          </el-descriptions-item>
          <el-descriptions-item label="耗时">
            {{ compareTime }}ms
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createCompare, getCompareStatus } from '@/api/compare'

const route = useRoute()
const router = useRouter()

// 比对类型
const compareType = computed(() => route.params.type || 'word')
const compareTypeDisplayName = computed(() => {
  const names = {
    word: 'Word',
    excel: 'Excel',
    pdf: 'PDF',
    mixed: '混合'
  }
  return names[compareType.value] || '文档'
})

// 接受的文件格式
const acceptFormats = computed(() => {
  const formats = {
    word: '.docx,.doc',
    excel: '.xlsx,.xls',
    pdf: '.pdf',
    mixed: '.docx,.doc,.xlsx,.xls,.pdf'
  }
  return formats[compareType.value] || '*'
})

// 上传URL
const uploadUrl = computed(() => {
  return `/api/compare/${compareType.value}/upload`
})

// 文件列表
const fileListA = ref([])
const fileListB = ref([])

// 上传的文件ID
const fileIdA = ref(null)
const fileIdB = ref(null)

// 比对选项
const compareOptions = ref({
  ignoreSpaces: true,
  ignoreCase: false,
  combineChanges: true,
  similarityThreshold: 0.8
})

// 比对状态
const comparing = ref(false)
const taskId = ref(null)
const taskStatus = ref('pending')
const progress = ref(0)
const progressMessage = ref('')

// 结果数据
const resultSimilarity = ref(0)
const diffCount = ref(0)
const compareTime = ref(0)
const taskCompleted = ref(false)

// 状态轮询定时器
let statusPolling = null

// 是否可以开始比对
const canStartCompare = computed(() => {
  return fileIdA.value && fileIdB.value && !comparing.value
})

// 上传成功的文件描述
const uploadedFilesDesc = computed(() => {
  if (fileIdA.value && fileIdB.value) {
    return '已完成'
  } else if (fileIdA.value || fileIdB.value) {
    return '进行中...'
  } else {
    return '等待上传'
  }
})

// 分析状态描述
const analyzingDesc = computed(() => {
  if (taskStatus.value === 'processing' && progress.value >= 25) {
    return '分析中...'
  } else if (taskStatus.value === 'completed') {
    return '已完成'
  } else {
    return '等待开始'
  }
})

// 计算状态描述
const computingDesc = computed(() => {
  if (taskStatus.value === 'processing' && progress.value >= 50) {
    return '计算中...'
  } else if (taskStatus.value === 'completed') {
    return '已完成'
  } else {
    return '等待开始'
  }
})

// 生成状态描述
const generatingDesc = computed(() => {
  if (taskStatus.value === 'processing' && progress.value >= 75) {
    return '生成中...'
  } else if (taskStatus.value === 'completed') {
    return '已完成'
  } else {
    return '等待开始'
  }
})

// 进度状态
const progressStatus = computed(() => {
  if (taskStatus.value === 'completed') return 'success'
  if (taskStatus.value === 'failed') return 'exception'
  return null
})

// 上传前验证
const beforeUpload = (file, type) => {
  const validTypes = getAcceptFormats()
  const fileExt = '.' + file.name.split('.').pop().toLowerCase()

  if (compareType.value !== 'mixed' && !validTypes.includes(fileExt)) {
    ElMessage.error(`不支持的文件格式，请上传 ${validTypes.join(', ')} 格式的文件`)
    return false
  }

  if (file.size > 200 * 1024 * 1024) {
    ElMessage.error('文件大小不能超过 200MB')
    return false
  }

  return true
}

// 上传成功处理
const handleUploadSuccess = (response, file, type) => {
  if (response.code === 200) {
    const fileId = response.data.fileId
    if (type === 'A') {
      fileIdA.value = fileId
    } else {
      fileIdB.value = fileId
    }
    ElMessage.success(`文档${type}上传成功`)
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

// 上传失败处理
const handleUploadError = (error) => {
  ElMessage.error('上传失败: ' + error.message)
}

// 移除文件
const handleRemove = (file, type) => {
  if (type === 'A') {
    fileIdA.value = null
  } else {
    fileIdB.value = null
  }
}

// 开始比对
const startCompare = async () => {
  if (!canStartCompare.value) return

  try {
    comparing.value = true
    progress.value = 10
    progressMessage.value = '正在创建比对任务...'

    const response = await createCompare({
      docType: compareType.value,
      fileA: fileIdA.value,
      fileB: fileIdB.value,
      options: compareOptions.value
    })

    if (response.code === 200) {
      taskId.value = response.data.taskId
      taskStatus.value = 'pending'
      startStatusPolling()
      ElMessage.success('比对任务已创建')
    } else {
      ElMessage.error(response.message || '创建任务失败')
      comparing.value = false
    }
  } catch (error) {
    ElMessage.error('创建比对任务失败: ' + error.message)
    comparing.value = false
  }
}

// 开始状态轮询
const startStatusPolling = () => {
  if (statusPolling) {
    clearInterval(statusPolling)
  }

  statusPolling = setInterval(async () => {
    try {
      const response = await getCompareStatus(taskId.value)
      if (response.code === 200) {
        const data = response.data
        taskStatus.value = data.status
        progress.value = data.progress || 0
        progressMessage.value = data.message || ''

        if (data.status === 'completed') {
          clearInterval(statusPolling)
          comparing.value = false
          taskCompleted.value = true

          // 更新结果数据
          if (data.result) {
            resultSimilarity.value = data.result.similarity || 0
            diffCount.value = data.result.diffCount || 0
            compareTime.value = data.result.compareTime || 0
          }

          ElMessage.success('比对完成！')
        } else if (data.status === 'failed') {
          clearInterval(statusPolling)
          comparing.value = false
          ElMessage.error('比对失败: ' + (data.errorMessage || '未知错误'))
        }
      }
    } catch (error) {
      console.error('获取任务状态失败:', error)
    }
  }, 2000) // 每2秒查询一次
}

// 查看结果
const viewResult = () => {
  if (!taskId.value || !taskCompleted.value) return

  const url = `/view/${taskId.value}`
  window.open(url, '_blank')
}

// 返回
const goBack = () => {
  router.push({ name: 'CompareMenu' })
}

// 获取进度步骤
const getProgressStep = () => {
  if (taskStatus.value === 'completed') return 4
  if (taskStatus.value === 'failed') return 0
  if (progress.value >= 75) return 3
  if (progress.value >= 50) return 2
  if (progress.value >= 25) return 1
  return 0
}

// 获取副标题
const getSubtitle = () => {
  const subtitles = {
    word: '基于NW段落对齐算法，支持词级差异分析',
    excel: '基于Sheet级对齐，支持单元格级差异比较',
    pdf: '基于页面级对齐，支持文本内容差异识别',
    mixed: '统一转为PDF格式后进行比对，支持跨格式比较'
  }
  return subtitles[compareType.value] || ''
}

// 获取标签类型
const getTagType = (type) => {
  const types = {
    word: 'primary',
    excel: 'success',
    pdf: 'warning',
    mixed: 'danger'
  }
  return types[type] || 'info'
}

// 获取状态标签类型
const getStatusTagType = (status) => {
  const types = {
    pending: 'info',
    processing: 'warning',
    completed: 'success',
    failed: 'danger'
  }
  return types[status] || 'info'
}

// 获取状态文本
const getStatusText = (status) => {
  const texts = {
    pending: '待处理',
    processing: '处理中',
    completed: '已完成',
    failed: '失败'
  }
  return texts[status] || status
}

// 获取相似度标签类型
const getSimilarityTagType = (similarity) => {
  if (similarity >= 0.8) return 'success'
  if (similarity >= 0.5) return 'warning'
  return 'danger'
}

// 获取接受的格式列表
const getAcceptFormats = () => {
  return acceptFormats.value.split(',').map(f => f.trim())
}

onMounted(() => {
  // 组件挂载时的处理
})

onUnmounted(() => {
  // 清理定时器
  if (statusPolling) {
    clearInterval(statusPolling)
  }
})
</script>

<style scoped>
.compare-detail-container {
  padding: 20px;
}

.header-content {
  display: flex;
  align-items: center;
  gap: 12px;
}

.subtitle {
  color: #666;
  font-size: 14px;
}

.upload-card {
  margin-top: 20px;
}

.upload-section {
  display: grid;
  grid-template-columns: 1fr 300px 1fr;
  gap: 20px;
}

.upload-pane h3 {
  text-align: center;
  margin-bottom: 16px;
  color: #333;
}

.options-pane {
  padding: 0 20px;
}

.options-pane h3 {
  text-align: center;
  margin-bottom: 16px;
  color: #333;
}

.option-desc {
  margin-left: 8px;
  color: #999;
  font-size: 12px;
}

.progress-card {
  margin-top: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.progress-info {
  margin-top: 20px;
  text-align: center;
}

.progress-info p {
  margin-top: 10px;
  color: #666;
}

.result-summary {
  margin-top: 20px;
}
</style>
