import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ManagerApprovalQueue } from './manager-approval-queue';

describe('ManagerApprovalQueue', () => {
  let component: ManagerApprovalQueue;
  let fixture: ComponentFixture<ManagerApprovalQueue>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ManagerApprovalQueue],
    }).compileComponents();

    fixture = TestBed.createComponent(ManagerApprovalQueue);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
