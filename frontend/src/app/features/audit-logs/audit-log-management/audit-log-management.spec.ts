import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AuditLogManagement } from './audit-log-management';

describe('AuditLogManagement', () => {
  let component: AuditLogManagement;
  let fixture: ComponentFixture<AuditLogManagement>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AuditLogManagement],
    }).compileComponents();

    fixture = TestBed.createComponent(AuditLogManagement);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
