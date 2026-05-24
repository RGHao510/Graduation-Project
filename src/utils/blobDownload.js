import { ElMessage } from 'element-plus'

const PDF_MAGIC = [0x25, 0x50, 0x44, 0x46] // %PDF

/**
 * 校验为 PDF 后触发下载；若为 JSON 错误体或其它内容则提示，避免保存成损坏的 .pdf
 */
export async function downloadBlobAsPdf(blob, filename) {
  if (!(blob instanceof Blob) || blob.size === 0) {
    ElMessage.error('导出文件为空')
    return
  }
  const buf = new Uint8Array(await blob.slice(0, 4).arrayBuffer())
  const isPdf =
    buf.length >= 4 && PDF_MAGIC.every((b, i) => buf[i] === b)
  if (!isPdf) {
    const text = await blob.text()
    try {
      const j = JSON.parse(text)
      ElMessage.error(j.message || '导出失败')
    } catch {
      ElMessage.error('下载内容不是有效的 PDF，请重试或联系管理员')
    }
    return
  }
  const url = window.URL.createObjectURL(blob)
  try {
    const a = document.createElement('a')
    a.href = url
    a.download = filename
    a.click()
  } finally {
    window.URL.revokeObjectURL(url)
  }
}

/** axios 在 responseType: blob 时，错误体也可能是 Blob */
export async function messageFromBlobError(error) {
  const data = error?.response?.data
  if (data instanceof Blob) {
    try {
      const text = await data.text()
      const j = JSON.parse(text)
      if (j.message) return String(j.message)
    } catch {
      /* ignore */
    }
    return '导出失败'
  }
  if (data && typeof data === 'object' && data.message) {
    return String(data.message)
  }
  return error?.message || '导出失败'
}
