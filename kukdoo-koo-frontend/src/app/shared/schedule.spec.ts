import { addDays, dateIn, scheduleLabel } from './schedule';

describe('schedule helpers', () => {
  it.each([
    ['Asia/Kolkata', '2027-01-03T18:29:59Z', '2027-01-03'],
    ['Asia/Kolkata', '2027-01-03T18:30:00Z', '2027-01-04'],
    ['America/New_York', '2027-01-04T04:59:59Z', '2027-01-03'],
    ['America/New_York', '2027-07-04T04:00:00Z', '2027-07-04'],
  ])('date in %s at %s is %s', (zone, at, expected) => {
    expect(dateIn(zone, new Date(at))).toBe(expected);
  });

  it.each([
    ['2027-12-31', 1, '2028-01-01'],
    ['2028-02-28', 1, '2028-02-29'],
    ['2027-03-01', -1, '2027-02-28'],
  ])('%s plus %i days is %s', (date, days, expected) => {
    expect(addDays(date, days)).toBe(expected);
  });

  it.each([
    ['2027-01-04', undefined, 'Today'],
    ['2027-01-05', '15:00', 'Tomorrow, 3:00 PM'],
    ['2027-01-03', '00:05', 'Yesterday, 12:05 AM'],
    ['2027-01-08', '12:30', 'Fri 8 Jan, 12:30 PM'],
    ['2028-02-01', undefined, '1 Feb 2028'],
  ])('%s %s reads "%s"', (date, time, expected) => {
    expect(scheduleLabel(date, time, '2027-01-04')).toBe(expected);
  });
});
