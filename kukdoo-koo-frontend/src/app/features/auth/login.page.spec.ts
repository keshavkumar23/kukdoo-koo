import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { ApiError } from '../../core/error/api-error';
import { LoginPage } from './login.page';

describe('LoginPage', () => {
  const auth = { login: vi.fn() };

  async function setup(returnUrl: string | null = null) {
    vi.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [LoginPage],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: auth },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { queryParamMap: convertToParamMap(returnUrl ? { returnUrl } : {}) } },
        },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(LoginPage);
    const router = TestBed.inject(Router);
    vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    const type = (selector: string, value: string) => {
      const input = el.querySelector<HTMLInputElement>(selector)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    };
    const submit = async () => {
      el.querySelector('form')!.dispatchEvent(new Event('submit'));
      await fixture.whenStable();
      fixture.detectChanges();
    };
    return { fixture, el, router, type, submit };
  }

  it('shows the brand name and tagline', async () => {
    const { el } = await setup();
    expect(el.querySelector('h1')?.textContent).toContain('kukdoo-koo');
    expect(el.textContent).toContain('Never miss a thing!');
  });

  it('does not call the API when fields are empty', async () => {
    const { submit } = await setup();
    await submit();
    expect(auth.login).not.toHaveBeenCalled();
  });

  it('logs in and navigates to the return URL', async () => {
    auth.login.mockResolvedValue(undefined);
    const { type, submit, router } = await setup('/today');
    type('input[formcontrolname=username]', ' me ');
    type('input[formcontrolname=password]', 'secret');
    await submit();
    expect(auth.login).toHaveBeenCalledWith('me', 'secret', true);
    expect(router.navigateByUrl).toHaveBeenCalledWith('/today');
  });

  it('ignores external return URLs', async () => {
    auth.login.mockResolvedValue(undefined);
    const { type, submit, router } = await setup('https://evil.example');
    type('input[formcontrolname=username]', 'me');
    type('input[formcontrolname=password]', 'secret');
    await submit();
    expect(router.navigateByUrl).toHaveBeenCalledWith('/dashboard');
  });

  it('shows the server message when login fails', async () => {
    auth.login.mockRejectedValue(new ApiError(401, 'Login failed', 'Incorrect username or password.'));
    const { el, type, submit } = await setup();
    type('input[formcontrolname=username]', 'me');
    type('input[formcontrolname=password]', 'wrong');
    await submit();
    expect(el.querySelector('[role=alert]')?.textContent).toContain('Incorrect username or password.');
  });
});
