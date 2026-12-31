import request from '@/utils/request'

/**
 * 创建比对任务
 * @param {Object} data 比对请求数据
 * @returns {Promise}
 */
export function createCompare(data) {
  return request({
    url: `/api/compare/${data.docType}/create`,
    method: 'post',
    data: data,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * 获取比对任务状态
 * @param {String} taskId 任务ID
 * @returns {Promise}
 */
export function getCompareStatus(taskId) {
  return request({
    url: `/api/compare/status/${taskId}`,
    method: 'get'
  })
}

/**
 * 获取比对结果
 * @param {String} sessionId 会话ID
 * @returns {Promise}
 */
export function getCompareResult(sessionId) {
  return request({
    url: `/api/compare/result/${sessionId}`,
    method: 'get'
  })
}

/**
 * 获取最近比对任务列表
 * @param {Object} params 查询参数
 * @returns {Promise}
 */
export function getRecentCompareTasks(params) {
  return request({
    url: '/api/compare/tasks/recent',
    method: 'get',
    params
  })
}

/**
 * 获取所有比对任务
 * @param {Object} params 查询参数
 * @returns {Promise}
 */
export function getCompareTasks(params) {
  return request({
    url: '/api/compare/tasks',
    method: 'get',
    params
  })
}

/**
 * 删除比对任务
 * @param {String} taskId 任务ID
 * @returns {Promise}
 */
export function deleteCompareTask(taskId) {
  return request({
    url: `/api/compare/tasks/${taskId}`,
    method: 'delete'
  })
}

/**
 * 下载比对结果文件
 * @param {String} sessionId 会话ID
 * @returns {Promise}
 */
export function downloadCompareResult(sessionId) {
  return request({
    url: `/api/compare/download/${sessionId}`,
    method: 'get',
    responseType: 'blob'
  })
}
