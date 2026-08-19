import type { Board } from '../types/board';
import { api } from './axios';
import { card as cardPath, list as listPath } from './paths';

export interface NewSubTask {
  name: string;
  description: string;
}

export interface CreateTaskCardRequest {
  name: string;
  description: string;
  subTasks: NewSubTask[];
  tagIds: string[];
}

export interface CreateChecklistCardRequest {
  name: string;
  description: string;
  /** Plain strings, not objects. */
  checkItems: string[];
  tagIds: string[];
}

export async function addTaskCard(
  boardId: string,
  listId: string,
  request: CreateTaskCardRequest,
): Promise<Board> {
  const { data } = await api.post<Board>(`${listPath(boardId, listId)}/cards/task`, request);
  return data;
}

export async function addChecklistCard(
  boardId: string,
  listId: string,
  request: CreateChecklistCardRequest,
): Promise<Board> {
  const { data } = await api.post<Board>(`${listPath(boardId, listId)}/cards/checklist`, request);
  return data;
}

/** Applies both the name and the description in one call. */
export async function updateCard(
  boardId: string,
  cardId: string,
  name: string,
  description: string,
): Promise<Board> {
  const { data } = await api.put<Board>(cardPath(boardId, cardId), { name, description });
  return data;
}

/** Deleting a card needs the list it currently lives in. */
export async function removeCard(boardId: string, listId: string, cardId: string): Promise<Board> {
  const { data } = await api.delete<Board>(`${listPath(boardId, listId)}/cards/${cardId}`);
  return data;
}

/**
 * Moves a card to another list. The backend appends it at the end; there is no destination index,
 * and moving into the undroppable list auto-completes the card.
 */
export async function moveCard(
  boardId: string,
  cardId: string,
  sourceListId: string,
  targetListId: string,
): Promise<Board> {
  const { data } = await api.post<Board>(`${cardPath(boardId, cardId)}/move`, {
    sourceListId,
    targetListId,
  });
  return data;
}

/** Toggles completion; the server decides whether this completes or uncompletes. */
export async function completeCard(
  boardId: string,
  cardId: string,
  sourceListId: string,
): Promise<Board> {
  const { data } = await api.post<Board>(`${cardPath(boardId, cardId)}/complete`, { sourceListId });
  return data;
}

// --- Subtasks (TASK cards only) -------------------------------------------------------------

export async function addSubTask(
  boardId: string,
  cardId: string,
  name: string,
  description: string,
): Promise<Board> {
  const { data } = await api.post<Board>(`${cardPath(boardId, cardId)}/subtasks`, {
    name,
    description,
  });
  return data;
}

export async function updateSubTask(
  boardId: string,
  cardId: string,
  subTaskId: string,
  name: string,
  description: string,
): Promise<Board> {
  const { data } = await api.put<Board>(`${cardPath(boardId, cardId)}/subtasks/${subTaskId}`, {
    name,
    description,
  });
  return data;
}

export async function removeSubTask(
  boardId: string,
  cardId: string,
  subTaskId: string,
): Promise<Board> {
  const { data } = await api.delete<Board>(`${cardPath(boardId, cardId)}/subtasks/${subTaskId}`);
  return data;
}

export async function setSubTaskCompleted(
  boardId: string,
  cardId: string,
  subTaskId: string,
  completed: boolean,
): Promise<Board> {
  const action = completed ? 'complete' : 'uncomplete';
  const { data } = await api.post<Board>(
    `${cardPath(boardId, cardId)}/subtasks/${subTaskId}/${action}`,
  );
  return data;
}

// --- Check items (CHECKLIST cards only) — note the hyphen in the path ------------------------

export async function addCheckItem(boardId: string, cardId: string, name: string): Promise<Board> {
  const { data } = await api.post<Board>(`${cardPath(boardId, cardId)}/check-items`, { name });
  return data;
}

export async function removeCheckItem(
  boardId: string,
  cardId: string,
  checkItemId: string,
): Promise<Board> {
  const { data } = await api.delete<Board>(
    `${cardPath(boardId, cardId)}/check-items/${checkItemId}`,
  );
  return data;
}

export async function setCheckItemChecked(
  boardId: string,
  cardId: string,
  checkItemId: string,
  checked: boolean,
): Promise<Board> {
  const action = checked ? 'check' : 'uncheck';
  const { data } = await api.post<Board>(
    `${cardPath(boardId, cardId)}/check-items/${checkItemId}/${action}`,
  );
  return data;
}

// --- Tag assignment ---------------------------------------------------------------------------

export async function addTagToCard(boardId: string, cardId: string, tagId: string): Promise<Board> {
  const { data } = await api.post<Board>(`${cardPath(boardId, cardId)}/tags/${tagId}`);
  return data;
}

export async function removeTagFromCard(
  boardId: string,
  cardId: string,
  tagId: string,
): Promise<Board> {
  const { data } = await api.delete<Board>(`${cardPath(boardId, cardId)}/tags/${tagId}`);
  return data;
}
