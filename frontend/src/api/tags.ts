import type { Board, Tag, TaggedCard } from '../types/board';
import { api } from './axios';
import { board as boardPath } from './paths';

export async function getTags(boardId: string): Promise<Tag[]> {
  const { data } = await api.get<Tag[]>(`${boardPath(boardId)}/tags`);
  return data;
}

export async function addTag(boardId: string, name: string, colorHex: string): Promise<Board> {
  const { data } = await api.post<Board>(`${boardPath(boardId)}/tags`, { name, colorHex });
  return data;
}

export async function renameTag(boardId: string, tagId: string, name: string): Promise<Board> {
  const { data } = await api.put<Board>(`${boardPath(boardId)}/tags/${tagId}/name`, { name });
  return data;
}

export async function recolorTag(boardId: string, tagId: string, colorHex: string): Promise<Board> {
  const { data } = await api.put<Board>(`${boardPath(boardId)}/tags/${tagId}/color`, { colorHex });
  return data;
}

export async function removeTag(boardId: string, tagId: string): Promise<Board> {
  const { data } = await api.delete<Board>(`${boardPath(boardId)}/tags/${tagId}`);
  return data;
}

/** Server-side filter: returns the matching cards together with the list each one lives in. */
export async function getCardsByTag(boardId: string, tagId: string): Promise<TaggedCard[]> {
  const { data } = await api.get<TaggedCard[]>(`${boardPath(boardId)}/tags/${tagId}/cards`);
  return data;
}
