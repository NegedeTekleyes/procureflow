import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FinanceApprovalQueue } from './finance-approval-queue';

describe('FinanceApprovalQueue', () => {
  let component: FinanceApprovalQueue;
  let fixture: ComponentFixture<FinanceApprovalQueue>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FinanceApprovalQueue],
    }).compileComponents();

    fixture = TestBed.createComponent(FinanceApprovalQueue);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
