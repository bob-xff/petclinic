/**
 * 宠物档案字段归一化辅助工具
 * 兼容后端英文枚举 (DOG / CAT / MALE / FEMALE) 与中文展示口径
 */

export function normalizeSpecies(raw) {
  const s = String(raw || '').trim().toLowerCase()
  if (!s) return 'other'
  if (s === 'cat' || s.includes('猫') || s.includes('英短') || s.includes('美短') || s.includes('布偶')) {
    return 'cat'
  }
  if (s === 'dog' || s.includes('犬') || s.includes('狗') || s.includes('金毛') || s.includes('柯基') || s.includes('柴犬') || s.includes('泰迪')) {
    return 'dog'
  }
  return 'other'
}

export function getSpeciesEmoji(raw) {
  const type = normalizeSpecies(raw)
  if (type === 'cat') return '🐱'
  if (type === 'dog') return '🐶'
  return '🐾'
}

export function normalizeGender(raw) {
  const s = String(raw ?? '').trim().toUpperCase()
  if (s === '1' || s === '公' || s === 'M' || s === 'MALE') return '公'
  if (s === '2' || s === '0' || s === '母' || s === 'F' || s === 'FEMALE') return '母'
  return '未知'
}

export function hasAllergy(raw) {
  const text = String(raw || '').trim()
  if (!text) return false
  const noneValues = ['无', '暂无', '无已知过敏史', '无过敏', '无特殊', 'none', 'null', '-', '--']
  return !noneValues.includes(text.toLowerCase()) && !noneValues.includes(text)
}
