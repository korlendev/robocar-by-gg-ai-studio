export interface RectLike {
  left: number;
  right: number;
  top: number;
  bottom: number;
  width: number;
  height: number;
}

/**
 * Returns true when the mobile viewport is in portrait orientation and
 * our CSS shell rotates the entire cockpit 90deg clockwise into landscape.
 */
export function isCssRotatedLandscape(): boolean {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return false;
  }
  return window.matchMedia('(max-width: 767px) and (orientation: portrait)').matches;
}

/**
 * Computes [0..1] ratio from visual TOP (0) to visual BOTTOM (1) inside a vertical track,
 * accounting for 90deg clockwise CSS rotation on portrait mobile viewports.
 */
export function getVerticalTrackProgress(
  rect: RectLike,
  clientX: number,
  clientY: number,
  rotated90Cw: boolean
): number {
  if (rotated90Cw) {
    if (rect.width <= 0) return 0;
    const raw = (rect.right - clientX) / rect.width;
    return Math.min(1, Math.max(0, raw));
  }
  if (rect.height <= 0) return 0;
  const raw = (clientY - rect.top) / rect.height;
  return Math.min(1, Math.max(0, raw));
}

/**
 * Computes [-1 (bottom)..+1 (top)] deflection from center for a vertical stick,
 * accounting for 90deg clockwise CSS rotation.
 */
export function getVerticalStickAxis(
  rect: RectLike,
  clientX: number,
  clientY: number,
  halfTravelPx: number,
  rotated90Cw: boolean
): number {
  if (halfTravelPx <= 0) return 0;
  const delta = rotated90Cw
    ? clientX - (rect.left + rect.width / 2)
    : rect.top + rect.height / 2 - clientY;
  return Math.min(1, Math.max(-1, delta / halfTravelPx));
}

/**
 * Computes [-1 (left)..+1 (right)] deflection from center for a horizontal stick,
 * accounting for 90deg clockwise CSS rotation.
 */
export function getHorizontalStickAxis(
  rect: RectLike,
  clientX: number,
  clientY: number,
  halfTravelPx: number,
  rotated90Cw: boolean
): number {
  if (halfTravelPx <= 0) return 0;
  const delta = rotated90Cw
    ? clientY - (rect.top + rect.height / 2)
    : clientX - (rect.left + rect.width / 2);
  return Math.min(1, Math.max(-1, delta / halfTravelPx));
}

/**
 * Computes [0..1] ratio from visual LEFT (0) to visual RIGHT (1) inside a horizontal slider track,
 * accounting for 90deg clockwise CSS rotation.
 */
export function getHorizontalTrackProgress(
  rect: RectLike,
  clientX: number,
  clientY: number,
  rotated90Cw: boolean
): number {
  if (rotated90Cw) {
    if (rect.height <= 0) return 0;
    const raw = (clientY - rect.top) / rect.height;
    return Math.min(1, Math.max(0, raw));
  }
  if (rect.width <= 0) return 0;
  const raw = (clientX - rect.left) / rect.width;
  return Math.min(1, Math.max(0, raw));
}
