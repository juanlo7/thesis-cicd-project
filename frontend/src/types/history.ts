export interface HistoryEntry {
  entryId: string;
  eventType: string;
  boardId: string | null;
  executedById: string | null;
  executedByEmail: string | null;
  executedByName: string | null;
  /** Already worded in Spanish by the backend. */
  description: string;
  /** ISO-8601 UTC, e.g. 2026-08-19T10:15:30.123Z */
  occurredAt: string | null;
}

/** Custom envelope from `HistoryPageResponseDTO`, not Spring's default `Page`. */
export interface HistoryPage {
  items: HistoryEntry[];
  /** Zero-indexed. */
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  /** Display string such as "occurredAt: DESC". */
  sort: string;
}
