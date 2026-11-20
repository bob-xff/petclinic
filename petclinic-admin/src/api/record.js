import request from '@/utils/request'

/**
 * 电子病历与质控追加记录 API
 * 规则：主诉/诊断/体重必填；提交后物理冻结不可修改，仅可追加日志(Addendum)
 */

// 根据就诊 ID 查询电子病历
export function getRecordByVisitId(visitId) {
  return request({
    url: `/records/visit/${visitId}`,
    method: 'get'
  })
}

// 首次录入并提交病历（校验必填项并物理锁定）
export function submitRecord(data) {
  return request({
    url: '/records/submit',
    method: 'post',
    data
  })
}

// 暂存病历草稿
export function saveDraftRecord(data) {
  return request({
    url: '/records/draft',
    method: 'post',
    data
  })
}

// 追加病历修正内容（质控审计日志）
export function addRecordLog(recordId, data = {}) {
  return request({
    url: '/records/append-log',
    method: 'post',
    data: {
      recordId,
      ...data
    }
  })
}

// 获取宠物全生命周期历史病历时间线
export function getPetRecordTimeline(petId) {
  return request({
    url: `/records/pet/${petId}/timeline`,
    method: 'get'
  })
}
