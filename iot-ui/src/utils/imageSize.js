/**
 * 图片尺寸工具：读实际宽高，按比例算出显示尺寸
 * 用于 logo 这类“宽度不固定”的图片，方形 / 横版 / 竖版都不拉伸
 */

/**
 * 等比缩放：在 maxWidth × maxHeight 的框内按比例放下
 * @param {Number} ratio 宽高比 width / height
 * @param {Number} maxWidth 最大宽
 * @param {Number} maxHeight 最大高
 * @param {Number} minHeight 最小高，避免超长横图被压成一条线
 */
export function fitBox(ratio, maxWidth, maxHeight, minHeight) {
  const r = ratio > 0 ? ratio : 1
  let width = maxHeight * r
  let height = maxHeight
  if (width > maxWidth) {
    width = maxWidth
    height = maxWidth / r
  }
  if (minHeight && height < minHeight) {
    height = minHeight
    width = minHeight * r
    // 抬高后如果超出最大宽，仍以最大宽为准
    if (width > maxWidth) {
      width = maxWidth
      height = maxWidth / r
    }
  }
  return {
    width: Math.round(width * 100) / 100,
    height: Math.round(height * 100) / 100
  }
}

/**
 * 读取图片实际尺寸，返回 { width, height, ratio }
 * 读失败返回 null（调用方退回默认方形尺寸）
 */
export function readImageSize(src) {
  return new Promise(resolve => {
    if (!src) {
      resolve(null)
      return
    }
    const img = new Image()
    img.onload = () => {
      if (img.naturalWidth && img.naturalHeight) {
        resolve({
          width: img.naturalWidth,
          height: img.naturalHeight,
          ratio: img.naturalWidth / img.naturalHeight
        })
        return
      }
      // SVG 在部分浏览器里 naturalWidth 为 0，退回解析 svg 标签
      resolve(readSvgSize(src))
    }
    img.onerror = () => resolve(null)
    img.src = src
  })
}

function readSvgSize(src) {
  return new Promise(resolve => {
    fetch(src)
      .then(res => (res.ok ? res.text() : ''))
      .then(text => {
        if (!text) {
          resolve(null)
          return
        }
        const doc = new DOMParser().parseFromString(text, 'image/svg+xml')
        const svg = doc.querySelector('svg')
        if (!svg) {
          resolve(null)
          return
        }
        let w = parseFloat(svg.getAttribute('width'))
        let h = parseFloat(svg.getAttribute('height'))
        if (!w || !h) {
          const viewBox = (svg.getAttribute('viewBox') || '').split(/[\s,]+/).map(Number)
          if (viewBox.length === 4 && viewBox[2] && viewBox[3]) {
            w = viewBox[2]
            h = viewBox[3]
          }
        }
        resolve(w && h ? { width: w, height: h, ratio: w / h } : null)
      })
      .catch(() => resolve(null))
  })
}
