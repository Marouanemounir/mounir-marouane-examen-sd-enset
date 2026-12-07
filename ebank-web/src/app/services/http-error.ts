import { HttpErrorResponse } from '@angular/common/http';

/** Les services renvoient le message metier en texte brut (ex. "RIB invalide : ..."). */
export function errorMessage(err: HttpErrorResponse): string {
  if (err.status === 0) return 'Service indisponible (gateway injoignable)';
  if (typeof err.error === 'string' && err.error) {
    try { return JSON.parse(err.error).message ?? err.error; } catch { return err.error; }
  }
  return err.message;
}
