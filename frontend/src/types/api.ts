/** Error envelope produced by `BoardRestExceptionHandler`. */
export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string | null;
  path: string;
}
