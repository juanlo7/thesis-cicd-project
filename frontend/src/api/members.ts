import type { Board, BoardRole } from '../types/board';
import { api } from './axios';
import { board as boardPath } from './paths';

/** Owner-only. Answers 200 with an empty body: the board is not returned. */
export async function inviteByEmail(boardId: string, email: string): Promise<void> {
  await api.post(`${boardPath(boardId)}/members/invite`, { email });
}

export async function changeMemberRole(
  boardId: string,
  targetUserId: string,
  role: BoardRole,
): Promise<Board> {
  const { data } = await api.put<Board>(`${boardPath(boardId)}/members/${targetUserId}/role`, {
    role,
  });
  return data;
}

export async function removeMember(boardId: string, targetUserId: string): Promise<Board> {
  const { data } = await api.delete<Board>(`${boardPath(boardId)}/members/${targetUserId}`);
  return data;
}
