export function formatDateTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

export function formatDate(value) {
  if (!value) return '—'
  return String(value).slice(0, 10)
}

export function formatTime(value) {
  if (!value) return '—'
  const text = String(value)
  // 兼容 "HH:mm:ss"（开放时段）与 "YYYY-MM-DDTHH:mm:ss"（活动时间）两种格式
  const timePart = text.includes('T')
    ? text.split('T')[1]
    : text.includes(' ')
      ? text.split(' ')[1]
      : text
  return timePart.slice(0, 5)
}

export function daysLeft(dueAt) {
  if (!dueAt) return null
  const due = new Date(String(dueAt).replace(' ', 'T'))
  const now = new Date()
  return Math.ceil((due - now) / 86400000)
}

export function loanStatusLabel(status) {
  return {
    ON_LOAN: '在借',
    OVERDUE: '已逾期',
    RETURNED: '已归还'
  }[status] || status
}

export function loanStatusClass(status) {
  return {
    ON_LOAN: 'badge-ok',
    OVERDUE: 'badge-danger',
    RETURNED: 'badge-muted'
  }[status] || 'badge-muted'
}

export function weekdayLabel(weekday) {
  if (weekday === 0) return '每天'
  return {
    1: '周一',
    2: '周二',
    3: '周三',
    4: '周四',
    5: '周五',
    6: '周六',
    7: '周日'
  }[weekday] || '—'
}

export function roleLabel(role) {
  return {
    ALL: '所有读者',
    READER: '读者',
    LIBRARIAN: '馆员'
  }[role] || role
}

export function openStateLabel(state) {
  return {
    OPEN: '开放中',
    RESTRICTED: '限馆员',
    CLOSED: '已关闭'
  }[state] || state
}

export function openStateClass(state) {
  return {
    OPEN: 'badge-ok',
    RESTRICTED: 'badge-warn',
    CLOSED: 'badge-muted'
  }[state] || 'badge-muted'
}

export function eventStatusLabel(status) {
  return {
    PUBLISHED: '已发布',
    DRAFT: '筹备中',
    CANCELLED: '已取消'
  }[status] || status
}

export function eventStatusClass(status) {
  return {
    PUBLISHED: 'badge-ok',
    DRAFT: 'badge-warn',
    CANCELLED: 'badge-muted'
  }[status] || 'badge-muted'
}

export function kindLabel(kind) {
  return {
    READING_ROOM: '阅览区',
    SEMINAR: '研讨室',
    SERVICE: '服务台',
    PRINT: '打印区',
    EXHIBITION: '展览区',
    CORRIDOR: '走廊'
  }[kind] || kind || '区域'
}

export function facilityLabel(type) {
  return {
    PRINTER: '打印机',
    WATER: '饮水机',
    SERVICE: '服务台',
    POWER: '电源插座',
    SELF_SERVICE: '自助设备',
    SEAT: '座位'
  }[type] || type || '设施'
}

export function facilityIcon(type) {
  return {
    PRINTER: 'printer',
    WATER: 'water',
    SERVICE: 'service',
    POWER: 'power',
    SELF_SERVICE: 'grid',
    SEAT: 'seat'
  }[type] || 'grid'
}
