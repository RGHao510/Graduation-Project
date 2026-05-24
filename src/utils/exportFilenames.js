/** Windows 等系统文件名非法字符 */
export function sanitizeFilenameSegment(s) {
  return String(s ?? '')
    .replace(/[\\/:*?"<>|]/g, '_')
    .replace(/\s+/g, ' ')
    .trim()
}

/**
 * PDF：记录ID_企业名称_检测状态_检测时间.pdf
 * 检测时间格式 yyyy-MM-dd HH-mm-ss（冒号改为 -，避免 Windows 文件名非法）
 */
export function buildPdfReportFilename(row) {
  const id = row?.id != null ? String(row.id) : '0'
  let ent = sanitizeFilenameSegment(row?.enterpriseName)
  if (!ent) ent = '未命名企业'
  const st =
    String(row?.status || '').toLowerCase() === 'compliant' ? '通过' : '不通过'
  let timePart = '未知时间'
  if (row?.detectTime != null && row.detectTime !== '') {
    const d = new Date(row.detectTime)
    if (!Number.isNaN(d.getTime())) {
      const y = d.getFullYear()
      const m = String(d.getMonth() + 1).padStart(2, '0')
      const day = String(d.getDate()).padStart(2, '0')
      const h = String(d.getHours()).padStart(2, '0')
      const min = String(d.getMinutes()).padStart(2, '0')
      const sec = String(d.getSeconds()).padStart(2, '0')
      timePart = `${y}-${m}-${day} ${h}-${min}-${sec}`
    }
  }
  return `${id}_${ent}_${st}_${timePart}.pdf`
}

/**
 * Excel：检测记录 + 导出时刻 yyyy-MM-dd HH-mm-ss（与要求一致，仅将时间中的 : 换为 -）
 */
export function buildDetectionRecordsExcelFilename() {
  const d = new Date()
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const h = String(d.getHours()).padStart(2, '0')
  const min = String(d.getMinutes()).padStart(2, '0')
  const sec = String(d.getSeconds()).padStart(2, '0')
  return `检测记录${y}-${m}-${day} ${h}-${min}-${sec}.xlsx`
}
