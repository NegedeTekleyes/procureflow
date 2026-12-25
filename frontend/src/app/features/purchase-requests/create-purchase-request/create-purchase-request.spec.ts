import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CreatePurchaseRequest } from './create-purchase-request';

describe('CreatePurchaseRequest', () => {
  let component: CreatePurchaseRequest;
  let fixture: ComponentFixture<CreatePurchaseRequest>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CreatePurchaseRequest],
    }).compileComponents();

    fixture = TestBed.createComponent(CreatePurchaseRequest);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
