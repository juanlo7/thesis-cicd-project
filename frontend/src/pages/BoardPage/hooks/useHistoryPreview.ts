import { useCallback, useEffect, useState } from 'react';
import { getBoardHistory } from '../../../api/history';
import type { HistoryEntry } from '../../../types/history';

const PREVIEW_SIZE = 6;

/**
 * Most recent entries for the side panel. `revision` is bumped by the board page after every
 * mutation so the preview stays in step with the board.
 */
export function useHistoryPreview(boardId: string, revision: number) {
  const [entries, setEntries] = useState<HistoryEntry[]>([]);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async (): Promise<void> => {
    setLoading(true);
    try {
      const page = await getBoardHistory(boardId, 0, PREVIEW_SIZE, 'desc');
      setEntries(page.items);
    } catch {
      // The history is auxiliary: if it fails, the board is still perfectly usable, so this
      // deliberately does not surface an error banner.
      setEntries([]);
    } finally {
      setLoading(false);
    }
  }, [boardId]);

  useEffect(() => {
    void load();
  }, [load, revision]);

  return { entries, loading };
}
