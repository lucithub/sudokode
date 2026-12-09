/**
 * Mirrors backend `com.sudokode.shared.error.ApiErrorResponse`.
 */
export interface ApiErrorResponse {
  readonly timestamp: string;
  readonly status: number;
  readonly errorCode: string;
  readonly message: string;
  readonly path: string;
  readonly requestId: string;
  readonly fieldErrors?: Readonly<Record<string, string>> | null;
}

export interface NormalizedApiError {
  readonly status: number;
  readonly errorCode: string;
  readonly message: string;
  readonly requestId: string | null;
}

export function isApiErrorResponse(value: unknown): value is ApiErrorResponse {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const candidate = value as Record<string, unknown>;
  return (
    typeof candidate['status'] === 'number' &&
    typeof candidate['errorCode'] === 'string' &&
    typeof candidate['message'] === 'string' &&
    typeof candidate['requestId'] === 'string'
  );
}
