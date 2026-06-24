import { CommonModule } from '@angular/common';
import { Component, OnInit, OnDestroy } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { Router } from '@angular/router';
import { LoginService } from '../../core/services/login.service';
import { ProfileService, ChangePasswordDTO } from '../../core/services/profile.service';
import { SidebarComponent } from '../../layouts/sidebar/sidebar.component';
import { Subject, takeUntil } from 'rxjs';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, SidebarComponent],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss'
})
export class ProfileComponent implements OnInit, OnDestroy {
  protected sidebarActiveTab = 'profile';
  protected avatarPreview = 'https://i.pravatar.cc/180?img=34';
  protected selectedAvatarFileName: string | null = null;
  protected selectedAvatarDataUrl: string | null = null;

  protected isSavingProfile = false;
  protected isChangingPassword = false;
  protected isLoadingProfile = true;
  protected profileMessage = '';
  protected passwordMessage = '';
  protected profileMessageType: 'success' | 'error' = 'success';
  protected passwordMessageType: 'success' | 'error' = 'success';

  protected readonly profileForm;
  protected readonly passwordForm;

  private destroy$ = new Subject<void>();

  constructor(
    private readonly fb: FormBuilder,
    private readonly router: Router,
    private readonly loginService: LoginService,
    private readonly profileService: ProfileService
  ) {
    this.profileForm = this.fb.group({
      fullName: this.fb.nonNullable.control('', [Validators.required, Validators.minLength(2)]),
      email: this.fb.nonNullable.control('', [Validators.required, Validators.email]),
      phone: this.fb.nonNullable.control('', [Validators.required, Validators.minLength(8)]),
      bio: this.fb.nonNullable.control('')
    });

    this.passwordForm = this.fb.group({
      oldPassword: this.fb.nonNullable.control('', [Validators.required, Validators.minLength(6)]),
      newPassword: this.fb.nonNullable.control('', [Validators.required, Validators.minLength(6)])
    });
  }

  ngOnInit(): void {
    this.loadProfile();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  private loadProfile(): void {
    this.isLoadingProfile = true;
    this.profileMessage = '';

    this.profileService
      .getProfile()
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (response) => {
          const profile = response.data;
          if (profile) {
            this.profileForm.patchValue({
              fullName: profile.fullname || '',
              email: profile.email || '',
              phone: profile.phone || '',
              bio: profile.bio || ''
            });

            if (profile.avatar) {
              this.avatarPreview = profile.avatar;
            }
          }

          this.isLoadingProfile = false;
        },
        error: (error) => {
          console.error('Failed to load profile:', error);
          this.isLoadingProfile = false;
          this.profileMessageType = 'error';
          this.profileMessage = 'Failed to load profile data. Using default values.';

          // Allow form to be edited even if load fails
          setTimeout(() => {
            this.profileMessage = '';
          }, 4000);
        }
      });
  }

  protected onSidebarTabChange(tab: string): void {
    this.sidebarActiveTab = tab;

    if (tab === 'new-message') {
      this.router.navigate(['/chat']);
      return;
    }

    if (tab === 'notifications') {
      this.router.navigate(['/notifications']);
      return;
    }

    if (tab === 'profile') {
      this.router.navigate(['/profile']);
    }
  }

  protected onSidebarProfileClick(): void {
    this.sidebarActiveTab = 'profile';
    this.router.navigate(['/profile']);
  }

  protected onSidebarLogout(): void {
    this.loginService.clear();
    this.router.navigate(['/login']);
  }

  protected onAvatarSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files && input.files.length > 0 ? input.files[0] : null;

    this.selectedAvatarFileName = file?.name || null;
    if (!file) {
      return;
    }

    // Show preview immediately
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        this.avatarPreview = reader.result;
        this.selectedAvatarDataUrl = reader.result;
      }
    };
    reader.readAsDataURL(file);
  }

  protected saveProfile(): void {
    if (this.profileForm.invalid) {
      this.profileForm.markAllAsTouched();
      this.profileMessageType = 'error';
      this.profileMessage = 'Please check profile information before saving.';
      return;
    }

    this.isSavingProfile = true;
    this.profileMessage = '';

    const profileData = this.profileForm.getRawValue();

    this.profileService
      .updateProfile({
        fullName: profileData.fullName,
        email: profileData.email,
        phone: profileData.phone,
        bio: profileData.bio,
        avatar: this.selectedAvatarDataUrl ?? this.avatarPreview
      })
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.isSavingProfile = false;
          this.profileMessageType = 'success';
          this.profileMessage = 'Profile updated successfully.';
          this.selectedAvatarFileName = null;
          this.selectedAvatarDataUrl = null;

          // Clear success message after 3 seconds
          setTimeout(() => {
            this.profileMessage = '';
          }, 3000);
        },
        error: (error) => {
          console.error('Failed to update profile:', error);
          this.isSavingProfile = false;
          this.profileMessageType = 'error';
          this.profileMessage = error?.error?.message || 'Failed to update profile. Please try again.';
        }
      });
  }

  protected changePassword(): void {
    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      this.passwordMessageType = 'error';
      this.passwordMessage = 'Please fix password form errors.';
      return;
    }

    this.isChangingPassword = true;
    this.passwordMessage = '';

    const passwordData: ChangePasswordDTO = this.passwordForm.getRawValue();

    this.profileService
      .changePassword(passwordData)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.isChangingPassword = false;
          this.passwordMessageType = 'success';
          this.passwordMessage = 'Password changed successfully.';
          this.passwordForm.reset({
            oldPassword: '',
            newPassword: ''
          });

          // Clear success message after 3 seconds
          setTimeout(() => {
            this.passwordMessage = '';
          }, 3000);
        },
        error: (error) => {
          console.error('Failed to change password:', error);
          this.isChangingPassword = false;
          this.passwordMessageType = 'error';
          this.passwordMessage = error?.error?.message || 'Failed to change password. Please try again.';
        }
      });
  }
}
