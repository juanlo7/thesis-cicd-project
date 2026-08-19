const HEX_COLOR = /^#[0-9a-fA-F]{6}$/;

export function isValidHexColor(value: string): boolean {
  return HEX_COLOR.test(value);
}

/**
 * Picks black or white text for a coloured chip, using the perceived-luminance formula so labels
 * stay readable on both dark and light tags.
 */
export function bestContrastingTextColor(hexColor: string): string {
  if (!isValidHexColor(hexColor)) {
    return '#ffffff';
  }
  const red = parseInt(hexColor.slice(1, 3), 16);
  const green = parseInt(hexColor.slice(3, 5), 16);
  const blue = parseInt(hexColor.slice(5, 7), 16);
  const luminance = (0.299 * red + 0.587 * green + 0.114 * blue) / 255;
  return luminance > 0.6 ? '#111111' : '#ffffff';
}
