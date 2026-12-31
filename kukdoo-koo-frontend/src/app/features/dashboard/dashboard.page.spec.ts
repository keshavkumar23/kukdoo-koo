import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../core/auth/auth.service';
import { Clock } from '../../core/time/clock';
import { DashboardPage } from './dashboard.page';

describe('DashboardPage', () => {
  it('greets the user by name for the time of day', async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardPage],
      providers: [
        { provide: Clock, useValue: { now: () => new Date(2027, 0, 4, 8, 0) } },
        { provide: AuthService, useValue: { user: signal({ username: 'me', displayName: 'Asha', timezone: 'Asia/Kolkata' }) } },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(DashboardPage);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('h1')?.textContent).toBe('Good morning, Asha');
    expect(el.querySelectorAll('.card').length).toBe(5);
  });
});
