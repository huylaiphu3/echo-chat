import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, OnInit, Output, OnDestroy, HostListener } from '@angular/core';
import { RedisService } from '../../core/services/redis.service';
import { Subscription, interval } from 'rxjs';

interface SidebarNavItem {
  id: string;
  iconClass: string;
  label: string;
  atBottom?: boolean;
}

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule],
  providers: [RedisService],
  templateUrl: './sidebar.component.html',
  styleUrl: './sidebar.component.scss'
})
export class SidebarComponent implements OnInit, OnDestroy {
  @Input() activeTab = 'new-message';
  @Output() tabChange = new EventEmitter<string>();
  @Output() profileClick = new EventEmitter<void>();
  @Output() logoutClick = new EventEmitter<void>();

  private pingSub!: Subscription;

  protected showUserMenuModal = false;

  readonly topItems: SidebarNavItem[] = [
    { id: 'new-message', iconClass: 'fas fa-paper-plane', label: 'New message' }
  ];

  readonly bottomItems: SidebarNavItem[] = [
    { id: 'profile', iconClass: 'fas fa-user', label: 'Profile', atBottom: true }
  ];

  constructor(private redisService: RedisService) {}

  ngOnInit() {
    this.redisService.ping().subscribe();
    this.pingSub = interval(60000).subscribe(() => {
      this.redisService.ping().subscribe({
        next: (res) => console.log('Redis ping response:', res),
        error: (err) => console.log('Redis ping error:', err)
      });
    });
  }

  ngOnDestroy() {
    if (this.pingSub) {
      this.pingSub.unsubscribe();
    }
  }

  selectTab(tab: string): void {
    this.tabChange.emit(tab);
  }

  onUserIconClick(event: MouseEvent): void {
    event.stopPropagation();
    this.showUserMenuModal = !this.showUserMenuModal;
  }

  closeUserMenu(): void {
    this.showUserMenuModal = false;
  }

  goToProfile(): void {
    this.showUserMenuModal = false;
    this.profileClick.emit();
  }

  logout(): void {
    this.showUserMenuModal = false;
    this.logoutClick.emit();
  }

  @HostListener('document:keydown.escape')
  onEscapeKey(): void {
    this.closeUserMenu();
  }
}
