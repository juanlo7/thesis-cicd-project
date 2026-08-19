import type { HistoryPage } from '../types/history';
import { api } from './axios';
import { board as boardPath } from './paths';

export type HistoryOrder = 'desc' | 'asc';

/**
 * Paginated board history. `page` is zero-indexed and `sort` follows Spring Data's
 * `property,direction` format.
 */
export async function getBoardHistory(
  boardId: string,
  page: number,
  size: number,
  order: HistoryOrder = 'desc',
): Promise<HistoryPage> {
  const { data } = await api.get<HistoryPage>(`${boardPath(boardId)}/history`, {
    params: { page, size, sort: `occurredAt,${order}` },
  });
  return data;
}
