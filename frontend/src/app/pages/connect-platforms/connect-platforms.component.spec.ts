import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ConnectPlatformsComponent } from './connect-platforms.component';

describe('ConnectPlatformsComponent', () => {
  let component: ConnectPlatformsComponent;
  let fixture: ComponentFixture<ConnectPlatformsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ConnectPlatformsComponent]
    })
    .compileComponents();
    
    fixture = TestBed.createComponent(ConnectPlatformsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
