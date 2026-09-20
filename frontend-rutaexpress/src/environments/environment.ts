export const environment = {
  production: false,
  msalConfig: {
    auth: {
      clientId: '39ddb988-401e-4194-b937-f32a74fde976', 
      authority: 'https://login.microsoftonline.com/d9ab0be1-7766-4967-8d06-2314dcb17071',
      redirectUri: window.location.origin
    }
  },
  apiConfig: {
    scopes: ['api://d7a86866-e36e-4142-91cc-aba754562988/Shipments.ReadWrite'],
    uri: 'https://2upg0h5xhh.execute-api.us-east-1.amazonaws.com/api'
  }
};
