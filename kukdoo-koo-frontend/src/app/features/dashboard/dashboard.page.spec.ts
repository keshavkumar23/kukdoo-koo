import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { Clock } from '../../core/time/clock';
import { CategoryApi } from '../../data/category.api';
import { Dashboard, Section } from '../../data/models';
import { TaskApi } from '../../data/task.api';
import { aTask } from '../../testing';
import { DashboardPage } from './dashboard.page';

const none: Section = { total: 0, items: [] };
const empty: Dashboard = {
  summary: { total: 0, completed: 0, pending: 0, overdue: 0, inbox: 0 },
  today: none, tomorrow: none, upcoming: none, overdue: none, attention: none, inbox: none, completed: none,
};

describe('DashboardPage', () => {
  async function render(data: Dashboard) {
    TestBed.configureTestingModule({
      imports: [DashboardPage],
      providers: [
        provideRouter([]),
        { provide: TaskApi, useValue: { dashboard: () => of(data) } },
        { provide: CategoryApi, useValue: { list: () => of([]) } },
        { provide: Clock, useValue: { now: () => new Date(2027, 0, 4, 8, 0) } },
        { provide: AuthService, useValue: { user: signal({ username: 'me', displayName: 'Asha', timezone: 'Asia/Kolkata' }) } },
      ],
    });
    const fixture = TestBed.createComponent(DashboardPage);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }
  const headings = (el: HTMLElement) => [...el.querySelectorAll('.section h2')].map((h) => h.textContent?.trim());

  it('greets the user and invites a first task when there is nothing yet', async () => {
    const el = await render(empty);
    expect(el.querySelector('h1')?.textContent).toBe('Good morning, Asha');
    expect(el.querySelectorAll('.card').length).toBe(5);
    expect(el.textContent).toContain('A fresh start');
    expect(headings(el)).toEqual([]);
  });

  it('shows counts, Today, and only the other sections that have tasks', async () => {
    const el = await render({
      ...empty,
      summary: { total: 8, completed: 0, pending: 8, overdue: 7, inbox: 0 },
      overdue: { total: 7, items: [aTask({ overdue: true })] },
    });
    expect([...el.querySelectorAll('.value')].map((v) => v.textContent)).toEqual(['8', '0', '8', '7', '0']);
    expect(headings(el)).toEqual(['Overdue 7', 'Today 0']);
    expect(el.textContent).toContain('Nothing planned for today.');
    expect(el.querySelector('.section a')?.textContent).toBe('View all');
  });
});
