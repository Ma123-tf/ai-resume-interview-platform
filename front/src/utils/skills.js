/**
 * 岗位技能字段在库中既有 JSON 数组字符串（["Java","SpringBoot"]），
 * 也有逗号分隔文本（Java,SpringBoot）。统一解析成字符串数组。
 */
export function parseSkills(raw) {
  if (raw == null || raw === '') return []
  if (Array.isArray(raw)) return raw.filter(Boolean).map(String)

  const text = String(raw).trim()
  if (text.startsWith('[')) {
    try {
      const arr = JSON.parse(text)
      if (Array.isArray(arr)) return arr.filter(Boolean).map(String)
    } catch (e) {
      // 非法 JSON，退化为分隔符解析
    }
  }
  return text
    .split(/[,，、;；|]/)
    .map((s) => s.replace(/^[\s"'\[\]]+|[\s"'\[\]]+$/g, ''))
    .filter(Boolean)
}
