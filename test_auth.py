import requests, json, time

# Get device code
r = requests.post('https://login.live.com/oauth20_connect.srf', data={
    'client_id': '00000000402b5328',
    'scope': 'XboxLive.signin offline_access',
    'response_type': 'device_code'
}, headers={'Content-Type': 'application/x-www-form-urlencoded'})
dc = r.json()
print('Device code:', dc['user_code'])
print('Verification URI:', dc['verification_uri'])
print('Enter code at:', dc['verification_uri'])

# Poll for token
device_code = dc['device_code']
interval = 5
print("\nWaiting for you to log in at microsoft.com/link...")
for i in range(180):  # 15 minutes max
    time.sleep(interval)
    r = requests.post('https://login.live.com/oauth20_token.srf', data={
        'client_id': '00000000402b5328',
        'grant_type': 'urn:ietf:params:oauth:grant-type:device_code',
        'device_code': device_code
    }, headers={'Content-Type': 'application/x-www-form-urlencoded'})
    token_resp = r.json()
    if 'access_token' in token_resp:
        ms_token = token_resp['access_token']
        print('\nMS token obtained:', ms_token[:50] + '...')
        break
    elif token_resp.get('error') == 'authorization_declined':
        print('Login declined')
        exit(1)
    elif token_resp.get('error') == 'expired_token':
        print('Device code expired')
        exit(1)
    elif token_resp.get('error') == 'slow_down':
        interval = token_resp.get('interval', interval + 5)
    if i % 6 == 0:
        print(f'  Still waiting... ({i * interval}s)')
else:
    print('Timeout')
    exit(1)

# XBL auth
r = requests.post('https://user.auth.xboxlive.com/user/authenticate', json={
    'Properties': {
        'AuthMethod': 'RPS',
        'SiteName': 'user.auth.xboxlive.com',
        'RpsTicket': 'd=' + ms_token
    },
    'RelyingParty': 'http://auth.xboxlive.com',
    'TokenType': 'JWT'
}, headers={'Content-Type': 'application/json', 'Accept': 'application/json'})
xbl_resp = r.json()
print('XBL response:', json.dumps(xbl_resp, indent=2))
xbl_token = xbl_resp.get('Token')
if not xbl_token:
    print('Failed to get XBL token')
    exit(1)
print('XBL token:', xbl_token[:50] + '...')

# Extract user hash (uhs) from XBL DisplayClaims
try:
    uhs = xbl_resp['DisplayClaims']['xui'][0]['uhs']
except Exception:
    print('Failed to extract user hash (uhs) from XBL response')
    exit(1)
print('User hash (uhs):', uhs)

# XSTS auth
r = requests.post('https://xsts.auth.xboxlive.com/xsts/authorize', json={
    'Properties': {
        'SandboxId': 'RETAIL',
        'UserTokens': [xbl_token]
    },
    'RelyingParty': 'rp://api.minecraftservices.com/',
    'TokenType': 'JWT'
}, headers={'Content-Type': 'application/json', 'Accept': 'application/json'})
xsts_resp = r.json()
print('XSTS response:', json.dumps(xsts_resp, indent=2))
xsts_token = xsts_resp.get('Token')
if not xsts_token:
    print('Failed to get XSTS token')
    exit(1)
print('XSTS token:', xsts_token[:50] + '...')

# MC login
r = requests.post('https://api.minecraftservices.com/authentication/login_with_xbox', json={
    'identityToken': 'XBL3.0 x=' + uhs + ';' + xsts_token
}, headers={'Content-Type': 'application/json', 'Accept': 'application/json'})
mc_resp = r.json()
print('MC login response:', json.dumps(mc_resp, indent=2))