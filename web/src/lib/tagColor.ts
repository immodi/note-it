const palette = [
  '#2F6F5E',
  '#8A5A3B',
  '#5B5FA8',
  '#9A4F6B',
  '#3D6E8C',
  '#7A6A2F',
]

export function tagColor(id: string, color: string | null): string {
  if (color) return color
  let hash = 0
  for (let index = 0; index < id.length; index += 1) {
    hash = (hash * 31 + id.charCodeAt(index)) >>> 0
  }
  return palette[hash % palette.length]
}
