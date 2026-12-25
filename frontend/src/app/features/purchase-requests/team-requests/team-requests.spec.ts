import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TeamRequests } from './team-requests';

describe('TeamRequests', () => {
  let component: TeamRequests;
  let fixture: ComponentFixture<TeamRequests>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TeamRequests],
    }).compileComponents();

    fixture = TestBed.createComponent(TeamRequests);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
