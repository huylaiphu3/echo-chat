import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {LoginService} from '../../core/services/login.service';
import {Router} from '@angular/router';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent {
  loginForm: FormGroup;
  submitted = false;
  showPassword = false;
  isSubmitting = false;
  feedbackMessage = '';
  feedbackType: 'success' | 'error' | null = null;

  constructor(private readonly fb: FormBuilder, private loginService: LoginService, private router: Router) {
    this.loginForm = this.fb.group({
      username: ['', Validators.required],
      password: ['', Validators.required],
      remember: [false]
    });
  }

  get f() {
    return this.loginForm.controls;
  }

  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }

  private setFeedback(type: 'success' | 'error', message: string): void {
    this.feedbackType = type;
    this.feedbackMessage = message;
  }

  onSubmit = () => {
    this.submitted = true;
    this.feedbackMessage = '';
    this.feedbackType = null;

    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      this.setFeedback('error', 'Please enter both username and password.');
      this.isSubmitting = false;
      return;
    }

    this.isSubmitting = true;
    const loginRequest = {
      username: this.loginForm.value.username.trim(),
      password: this.loginForm.value.password
    };

    this.loginService.login(loginRequest).subscribe({
      next: (response) => {
        console.log('Login response:', response);

        const accessToken = response?.body?.data?.accessToken;
        if (accessToken) {
          this.loginService.setAccessToken(accessToken, this.loginForm.value.remember === true);
          this.setFeedback('success', 'Login successful. Redirecting...');
          this.isSubmitting = false;

          setTimeout(() => {
            this.router.navigate(['/chat']);
          }, 500);
        } else {
          const errorMsg = response?.error?.message || 'Login failed. Please check your data and try again.';
          this.setFeedback('error', errorMsg);
          this.isSubmitting = false;
        }
      },
      error: (error) => {
        console.error('Login error response:', error);
        this.setFeedback('error', 'Incorrect username or password.');

        this.isSubmitting = false;
      }
    });
  }
}
