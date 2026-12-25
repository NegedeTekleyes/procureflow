import { HttpInterceptorFn } from '@angular/common/http';
import { Auth } from '../services/auth.service';
import { inject } from '@angular/core';
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(Auth)
  const token = auth.getAccessToken()

  // do not attach anaccess to login or refreesh requests
  const isAuthRequest = 
  req.url.includes('/api/v1/auth/login') || req.url.includes('/api/v1/auth/refresh')

  if(!token || isAuthRequest){
    return next(req)
  }

  const authenticatedRequest = req.clone({
    setHeaders:{
      Authorization: `Bearer ${token}`
    }
  })
  return next(authenticatedRequest);
};
