import { useCallback, useEffect, useState } from 'react';
import { toErrorMessage } from '../../../api/axios';
import { getBoard } from '../../../api/boards';
import type { Board } from '../../../types/board';

export interface UseBoardResult {
  board: Board | null;
  loading: boolean;
  /** True while a mutation is in flight, so the UI can disable its controls. */
  busy: boolean;
  error: string | null;
  clearError: () => void;
  /** Re-fetches the board from the server. */
  reload: () => Promise<void>;
  /**
   * Runs a mutation and replaces the whole board with whatever it returns.
   *
   * Every mutating endpoint answers with the complete board aggregate, so there is nothing to
   * patch: the response *is* the new state. Errors are captured here, which is what keeps callers
   * from leaving promises unhandled.
   *
   * Resolves to true when the mutation succeeded.
   */
  apply: (mutation: () => Promise<Board>, fallbackMessage?: string) => Promise<boolean>;
}

export function useBoard(boardId: string): UseBoardResult {
  const [board, setBoard] = useState<Board | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const reload = useCallback(async (): Promise<void> => {
    setLoading(true);
    try {
      setBoard(await getBoard(boardId));
      setError(null);
    } catch (caught) {
      setError(toErrorMessage(caught, 'No se ha podido cargar el tablero.'));
    } finally {
      setLoading(false);
    }
  }, [boardId]);

  useEffect(() => {
    void reload();
  }, [reload]);

  const apply = useCallback(
    async (
      mutation: () => Promise<Board>,
      fallbackMessage = 'No se ha podido completar la operación.',
    ): Promise<boolean> => {
      setBusy(true);
      try {
        setBoard(await mutation());
        setError(null);
        return true;
      } catch (caught) {
        setError(toErrorMessage(caught, fallbackMessage));
        return false;
      } finally {
        setBusy(false);
      }
    },
    [],
  );

  const clearError = useCallback(() => setError(null), []);

  return { board, loading, busy, error, clearError, reload, apply };
}
