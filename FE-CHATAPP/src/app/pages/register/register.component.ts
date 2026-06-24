import { CommonModule } from '@angular/common';
import { Component, OnDestroy } from '@angular/core';
import { RegisterService} from '../../core/services/register.service';
import { Router } from '@angular/router';
import {
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './register.component.html',
  styleUrl: './register.component.scss'
})
export class RegisterComponent implements OnDestroy {
  registerForm: FormGroup;
  submitted = false;
  showPassword = false;
  isSubmitting = false;
  feedbackMessage = '';
  feedbackType: 'success' | 'error' | null = null;
  avatarFileName = '';
  avatarPreviewUrl: string | null = null;

  constructor(private readonly fb: FormBuilder, private router: Router, private registerService : RegisterService ) {
    this.registerForm = this.fb.group({
      username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50)]],
      password: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(100)]],
      avatarUrl: [null, Validators.required]
    });
  }

  get f() {
    return this.registerForm.controls;
  }

  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }

  private setFeedback(type: 'success' | 'error', message: string): void {
    this.feedbackType = type;
    this.feedbackMessage = message;
  }

  onAvatarChange(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;

    this.clearAvatarPreview();
    this.avatarFileName = file?.name ?? '';
    this.registerForm.patchValue({ avatarUrl: file });
    this.registerForm.get('avatarUrl')?.markAsDirty();

    if (file?.type.startsWith('image/')) {
      this.avatarPreviewUrl = URL.createObjectURL(file);
    }
  }

  ngOnDestroy(): void {
    this.clearAvatarPreview();
  }

  private clearAvatarPreview(): void {
    if (this.avatarPreviewUrl) {
      URL.revokeObjectURL(this.avatarPreviewUrl);
      this.avatarPreviewUrl = null;
    }
  }

  onSubmit = () => {
    this.submitted = true;
    this.feedbackMessage = '';
    this.feedbackType = null;

    if (this.registerForm.invalid) {
      this.registerForm.markAllAsTouched();
      this.registerForm.get('avatarUrl')?.markAsTouched();
      this.setFeedback('error', 'Please complete all required fields and select an avatar.');
      return;
    }

    const avatarFile = this.f['avatarUrl'].value as File | null;
    if (!avatarFile) {
      this.setFeedback('error', 'Avatar image is required');
      this.isSubmitting = false;
      return;
    }

    // Validate file is actually an image
    if (!avatarFile.type.startsWith('image/')) {
      this.setFeedback('error', 'Avatar must be an image file (JPEG, PNG, etc.)');
      this.isSubmitting = false;
      return;
    }

    const formData = new FormData();
    formData.append('username', this.f['username'].value);
    formData.append('password', this.f['password'].value);
    formData.append('avatarUrl', avatarFile);

    this.isSubmitting = true;
    this.registerService.register(formData).subscribe({
      next: (response) => {
        console.log('Registration response:', response);
        if (response?.success === true) {
          this.setFeedback('success', 'Registration successful! Redirecting to login...');
          setTimeout(() => {
            this.router.navigate(['/login']);
          }, 1500);
        } else {
          this.setFeedback('error', 'Registration failed. Please try again.');
          this.isSubmitting = false;
        }
      },
      error: (error) => {
        console.error('Registration error:', error);
        this.setFeedback('error', 'Registration failed. Please try again.');
        this.isSubmitting = false;
      }
    });
  }
}
