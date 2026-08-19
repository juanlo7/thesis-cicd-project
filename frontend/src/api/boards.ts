import type { Board } from '../types/board';
import { api } from './axios';
import { BOARDS, board as boardPath } from './paths';

export async function getBoards(): Promise<Board[]> {
  const { data } = await api.get<Board[]>(BOARDS);
  return data;
}

export async function getBoard(boardId: string): Promise<Board> {
  const { data } = await api.get<Board>(boardPath(boardId));
  return data;
}

export interface CreateBoardRequest {
  name: string;
  defaultListTitle: string;
  defaultListMaxSize: number;
  finishedListTitle: string;
  finishedListMaxSize: number;
}

export async function createBoard(request: CreateBoardRequest): Promise<Board> {
  const { data } = await api.post<Board>(BOARDS, request);
  return data;
}

export async function renameBoard(boardId: string, name: string): Promise<Board> {
  const { data } = await api.put<Board>(boardPath(boardId), { name });
  return data;
}

/** Answers 204 with no body, so there is no board to return. */
export async function deleteBoard(boardId: string): Promise<void> {
  await api.delete(boardPath(boardId));
}

export async function lockBoard(boardId: string): Promise<Board> {
  const { data } = await api.post<Board>(`${boardPath(boardId)}/lock`);
  return data;
}

export async function unlockBoard(boardId: string): Promise<Board> {
  const { data } = await api.post<Board>(`${boardPath(boardId)}/unlock`);
  return data;
}

/** The invitation "code" is the board's own UUID. */
export async function joinBoard(code: string): Promise<Board> {
  const { data } = await api.post<Board>(`${BOARDS}/join`, { code });
  return data;
}
