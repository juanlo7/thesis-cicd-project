import type { Board } from '../types/board';
import { api } from './axios';
import { board as boardPath, list as listPath } from './paths';

/** Lists are created and renamed with `name`, but read back as `title`. */
export async function addList(boardId: string, name: string, maxSize: number): Promise<Board> {
  const { data } = await api.post<Board>(`${boardPath(boardId)}/lists`, { name, maxSize });
  return data;
}

export async function renameList(boardId: string, listId: string, name: string): Promise<Board> {
  const { data } = await api.put<Board>(listPath(boardId, listId), { name });
  return data;
}

export async function removeList(boardId: string, listId: string): Promise<Board> {
  const { data } = await api.delete<Board>(listPath(boardId, listId));
  return data;
}

/** `targetIndex` is a primitive int on the server, so it must always be sent. */
export async function moveList(
  boardId: string,
  listId: string,
  targetIndex: number,
): Promise<Board> {
  const { data } = await api.post<Board>(`${listPath(boardId, listId)}/move`, { targetIndex });
  return data;
}
