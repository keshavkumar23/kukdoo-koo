import { Type } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { AuthService } from '../../core/auth/auth.service';
import { Clock } from '../../core/time/clock';
import { aTask } from '../../testing';
import { ReasonDialog } from './reason.dialog';
import { RescheduleDialog } from './reschedule.dialog';

describe('task dialogs', () => {
  const ref = { close: vi.fn() };

  async function open<T>(component: Type<T>, data: unknown) {
    ref.close.mockReset();
    TestBed.configureTestingModule({
      imports: [component],
      providers: [
        { provide: MatDialogRef, useValue: ref },
        { provide: MAT_DIALOG_DATA, useValue: data },
        { provide: Clock, useValue: { now: () => new Date('2027-01-04T04:30:00Z') } },
        { provide: AuthService, useValue: { user: () => ({ timezone: 'Asia/Kolkata' }) } },
      ],
    });
    const fixture = TestBed.createComponent(component);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    return {
      el,
      type(name: string, value: string) {
        const input = el.querySelector<HTMLInputElement>(`[formcontrolname=${name}]`)!;
        input.value = value;
        input.dispatchEvent(new Event('input'));
      },
      async submit() {
        const event = new Event('submit', { cancelable: true });
        el.querySelector('form')!.dispatchEvent(event);
        await fixture.whenStable();
        // An unhandled submit would reload the page in a real browser.
        expect(event.defaultPrevented).toBe(true);
      },
    };
  }

  it('returns a trimmed reason, or null when left empty', async () => {
    const dialog = await open(ReasonDialog, { title: 'Cancel?', taskTitle: 'Pay bill', confirmLabel: 'Cancel task' });
    await dialog.submit();
    expect(ref.close).toHaveBeenLastCalledWith({ reason: null });
    dialog.type('reason', ' No time ');
    await dialog.submit();
    expect(ref.close).toHaveBeenLastCalledWith({ reason: 'No time' });
  });

  it('reschedules with a quick date, keeping the time', async () => {
    const dialog = await open(RescheduleDialog, aTask({ scheduledDate: '2027-01-03', scheduledTime: '17:00' }));
    [...dialog.el.querySelectorAll<HTMLElement>('mat-chip-option')].find((c) => c.textContent?.includes('Tomorrow'))!.click();
    await dialog.submit();
    expect(ref.close).toHaveBeenCalledWith({ date: '2027-01-05', time: '17:00', reason: null });
  });

  it('needs a date to reschedule', async () => {
    const dialog = await open(RescheduleDialog, aTask());
    await dialog.submit();
    expect(ref.close).not.toHaveBeenCalled();
  });
});
