import { useCallback, useEffect, useState } from 'react';
import { getCardsByTag } from '../../../api/tags';
import type { Card } from '../../../types/board';

/**
 * Server-side tag filter. Returns the cards to show per list, or null when no filter is active.
 *
 * `revision` is bumped after every mutation so the filtered view keeps up with the board.
 */
export function useTagFilter(boardId: string, tagId: string | null, revision: number) {
  const [cardsByList, setCardsByList] = useState<Map<string, Card[]> | null>(null);
  const [loading, setLoading] = useState(false);

  const load = useCallback(async (): Promise<void> => {
    if (tagId === null) {
      setCardsByList(null);
      return;
    }
    setLoading(true);
    try {
      const tagged = await getCardsByTag(boardId, tagId);
      const grouped = new Map<string, Card[]>();
      for (const entry of tagged) {
        const existing = grouped.get(entry.listId) ?? [];
        existing.push(entry.card);
        grouped.set(entry.listId, existing);
      }
      setCardsByList(grouped);
    } catch {
      // A failing filter should not blank the board: fall back to showing everything.
      setCardsByList(null);
    } finally {
      setLoading(false);
    }
  }, [boardId, tagId]);

  useEffect(() => {
    void load();
  }, [load, revision]);

  return { cardsByList, loading };
}
