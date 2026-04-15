const OSS_DOMAIN = import.meta.env.VITE_OSS_DOMAIN || 'https://oss-ysf.oss-cn-guangzhou.aliyuncs.com/cute-game/'

export function getFullUrl(path) {
  if (!path) return ''
  if (path.startsWith('http://') || path.startsWith('https://') || path.startsWith('data:')) return path
  if (path.startsWith('/uploads/')) return OSS_DOMAIN + path.replace('/uploads/', '')
  return path
}
