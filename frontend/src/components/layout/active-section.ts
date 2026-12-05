/**
 * Index of the section to highlight: the last one whose top has reached the reading line. Once the
 * page is scrolled to the bottom the last section wins, because a short last section can never
 * reach the reading line.
 */
export function pickActiveSection(tops: number[], readingLine: number, scrolledToBottom: boolean): number {
  if (tops.length === 0) return -1
  if (scrolledToBottom) return tops.length - 1
  let index = 0
  tops.forEach((top, position) => {
    if (top <= readingLine) index = position
  })
  return index
}
