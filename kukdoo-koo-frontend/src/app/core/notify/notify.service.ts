import { Injectable, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

/** Small wrapper around the snackbar so feature code never configures it directly. */
@Injectable({ providedIn: 'root' })
export class NotifyService {
  private readonly snackBar = inject(MatSnackBar);

  info(message: string): void {
    this.snackBar.open(message, 'OK', { duration: 4000 });
  }

  undoable(message: string, undo: () => void): void {
    this.snackBar.open(message, 'Undo', { duration: 7000 }).onAction().subscribe(undo);
  }

  error(message: string): void {
    this.snackBar.open(message, 'Dismiss', { duration: 6000, politeness: 'assertive' });
  }
}
