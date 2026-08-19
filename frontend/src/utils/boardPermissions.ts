import type { Board, BoardRole, Member } from '../types/board';

export function findMemberByEmail(board: Board, email: string | undefined): Member | undefined {
  if (!email) {
    return undefined;
  }
  return board.members.find((member) => member.email === email);
}

export function roleOf(board: Board, email: string | undefined): BoardRole | undefined {
  return findMemberByEmail(board, email)?.role;
}

export function isOwner(board: Board, email: string | undefined): boolean {
  return roleOf(board, email) === 'OWNER';
}

/** OWNER and WRITER may change the board's contents; READER may only look. */
export function canWrite(board: Board, email: string | undefined): boolean {
  const role = roleOf(board, email);
  return role === 'OWNER' || role === 'WRITER';
}

/**
 * Whether content-editing actions are available right now.
 *
 * A LOCKED board forbids adding lists and cards, renaming and deleting — but moving cards between
 * its lists is still allowed, which is why moving is checked separately.
 */
export function canEditContent(board: Board, email: string | undefined): boolean {
  return canWrite(board, email) && board.state === 'ACTIVE';
}

/** Moving cards survives the lock; only write permission is required. */
export function canMoveCards(board: Board, email: string | undefined): boolean {
  return canWrite(board, email);
}
