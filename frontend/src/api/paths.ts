/** Base path of the board API, relative to the Axios instance's `/api` baseURL. */
export const BOARDS = '/app/v1/boards';

export const board = (boardId: string): string => `${BOARDS}/${boardId}`;
export const list = (boardId: string, listId: string): string =>
  `${board(boardId)}/lists/${listId}`;
export const card = (boardId: string, cardId: string): string =>
  `${board(boardId)}/cards/${cardId}`;
