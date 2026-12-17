import { ApiClientError } from '../api/client';

interface ErrorBannerProps {
  error: unknown;
  onDismiss?: () => void;
}

export function ErrorBanner({ error, onDismiss }: ErrorBannerProps) {
  if (!error) return null;

  const isApiError = error instanceof ApiClientError;
  const message = isApiError
    ? error.message
    : error instanceof Error
      ? error.message
      : 'An unexpected error occurred';

  const statusLabel = isApiError
    ? error.status === 401
      ? 'Unauthorized (401)'
      : error.status === 403
        ? 'Forbidden (403)'
        : error.status === 429
          ? 'Rate Limited (429)'
          : `Error (${error.status})`
    : 'Error';

  return (
    <div className="error-banner" role="alert">
      <div className="error-banner-head">
        <strong>
          {statusLabel}
          {isApiError ? ` · ${error.code}` : ''}
        </strong>
        {onDismiss && (
          <button type="button" className="btn-link" onClick={onDismiss}>
            Dismiss
          </button>
        )}
      </div>
      <p>{message}</p>
      {isApiError && error.details?.fieldErrors && error.details.fieldErrors.length > 0 && (
        <ul className="error-fields">
          {error.details.fieldErrors.map((fe, idx) => (
            <li key={`${fe.field}-${idx}`}>
              <code>{fe.field}</code>: {fe.message}
            </li>
          ))}
        </ul>
      )}
      {isApiError && error.requestId && (
        <p className="error-req-id">
          Request ID: <code>{error.requestId}</code>
        </p>
      )}
    </div>
  );
}
