/**
 * 轻量 Markdown 渲染器（纯函数，转义优先，杜绝 XSS）
 * 支持：代码块、行内代码、加粗、斜体、标题、无序/有序列表、表格、引用、链接、分隔线、换行
 */

function escapeHtml(text) {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function inline(text) {
  let out = escapeHtml(text)
  // 行内代码
  out = out.replace(/`([^`]+)`/g, (_, code) => `<code>${code}</code>`)
  // 加粗
  out = out.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
  // 斜体
  out = out.replace(/\*([^*]+)\*/g, '<em>$1</em>')
  // 链接
  out = out.replace(
    /\[([^\]]+)\]\((https?:\/\/[^)\s]+)\)/g,
    '<a href="$2" target="_blank" rel="noopener noreferrer">$1</a>'
  )
  return out
}

function renderTable(lines) {
  const rows = lines.map((line) =>
    line
      .trim()
      .replace(/^\||\|$/g, '')
      .split('|')
      .map((cell) => cell.trim())
  )
  // 第二行是分隔符 |---|---|
  const header = rows[0]
  const body = rows.slice(2)
  let html = '<table><thead><tr>'
  header.forEach((cell) => (html += `<th>${inline(cell)}</th>`))
  html += '</tr></thead><tbody>'
  body.forEach((row) => {
    html += '<tr>' + row.map((cell) => `<td>${inline(cell)}</td>`).join('') + '</tr>'
  })
  html += '</tbody></table>'
  return html
}

export function renderMarkdown(source) {
  const lines = source.split('\n')
  const html = []
  let i = 0

  while (i < lines.length) {
    const line = lines[i]

    // 代码块
    if (/^```/.test(line.trim())) {
      const buf = []
      i++
      while (i < lines.length && !/^```/.test(lines[i].trim())) {
        buf.push(lines[i])
        i++
      }
      i++ // 跳过结束 ```
      const lang = line.trim().slice(3)
      html.push(
        `<pre><div class="code-head"><span>${escapeHtml(lang || 'code')}</span></div><code>${escapeHtml(buf.join('\n'))}</code></pre>`
      )
      continue
    }

    // 表格（连续的 | 开头行，且第二行含 ---）
    if (/^\|.*\|$/.test(line.trim()) && i + 1 < lines.length && /^\|[\s\-:|]+\|$/.test(lines[i + 1].trim())) {
      const buf = []
      while (i < lines.length && /^\|.*\|$/.test(lines[i].trim())) {
        buf.push(lines[i])
        i++
      }
      html.push(renderTable(buf))
      continue
    }

    // 标题
    const heading = line.match(/^(#{1,4})\s+(.*)$/)
    if (heading) {
      const level = heading[1].length
      html.push(`<h${level}>${inline(heading[2])}</h${level}>`)
      i++
      continue
    }

    // 分隔线
    if (/^\s*(-{3,}|\*{3,})\s*$/.test(line)) {
      html.push('<hr>')
      i++
      continue
    }

    // 引用
    if (/^>\s?/.test(line)) {
      const buf = []
      while (i < lines.length && /^>\s?/.test(lines[i])) {
        buf.push(lines[i].replace(/^>\s?/, ''))
        i++
      }
      html.push(`<blockquote>${buf.map(inline).join('<br>')}</blockquote>`)
      continue
    }

    // 无序列表
    if (/^\s*[-*]\s+/.test(line)) {
      const buf = []
      while (i < lines.length && /^\s*[-*]\s+/.test(lines[i])) {
        buf.push(lines[i].replace(/^\s*[-*]\s+/, ''))
        i++
      }
      html.push(`<ul>${buf.map((item) => `<li>${inline(item)}</li>`).join('')}</ul>`)
      continue
    }

    // 有序列表
    if (/^\s*\d+\.\s+/.test(line)) {
      const buf = []
      while (i < lines.length && /^\s*\d+\.\s+/.test(lines[i])) {
        buf.push(lines[i].replace(/^\s*\d+\.\s+/, ''))
        i++
      }
      html.push(`<ol>${buf.map((item) => `<li>${inline(item)}</li>`).join('')}</ol>`)
      continue
    }

    // 空行
    if (!line.trim()) {
      i++
      continue
    }

    // 普通段落（聚合到下一个空行前的连续行）
    const buf = [line]
    i++
    while (
      i < lines.length &&
      lines[i].trim() &&
      !/^(```|#{1,4}\s|>|\s*[-*]\s|\s*\d+\.\s|\|)/.test(lines[i])
    ) {
      buf.push(lines[i])
      i++
    }
    html.push(`<p>${buf.map(inline).join('<br>')}</p>`)
  }

  return html.join('\n')
}
