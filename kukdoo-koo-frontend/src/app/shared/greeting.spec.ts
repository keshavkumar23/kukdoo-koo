import { greetingFor } from './greeting';

const at = (hour: number, minute = 0) => new Date(2027, 0, 1, hour, minute);

describe('greetingFor', () => {
  it.each([
    [5, 0, 'Good morning'],
    [11, 59, 'Good morning'],
    [12, 0, 'Good afternoon'],
    [16, 59, 'Good afternoon'],
    [17, 0, 'Good evening'],
    [23, 30, 'Good evening'],
    [0, 15, 'Good evening'],
    [4, 59, 'Good evening'],
  ])('%i:%i → %s', (hour, minute, expected) => {
    expect(greetingFor(at(hour, minute))).toBe(expected);
  });
});
