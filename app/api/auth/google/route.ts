import { createClient } from '@supabase/supabase-js';
import { NextResponse } from 'next/server';
import { getOrCreateGoogleAccount } from '@/lib/server-accounts';
import { setAuthSession } from '@/lib/server-auth-session';

export async function POST(request: Request) {
  const supabaseUrl = process.env.NEXT_PUBLIC_SUPABASE_URL;
  const supabaseAnonKey = process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY;

  if (!supabaseUrl || !supabaseAnonKey) {
    return NextResponse.json(
      { message: 'Google sign-in needs the Supabase URL and anon key configured.' },
      { status: 503 },
    );
  }

  const accessToken = request.headers.get('authorization')?.match(/^Bearer\s+(.+)$/i)?.[1];
  let googleIdToken = '';
  let nonce = '';

  if (!accessToken) {
    try {
      const body = await request.json();
      googleIdToken = typeof body.idToken === 'string' ? body.idToken : '';
      nonce = typeof body.nonce === 'string' ? body.nonce : '';
    } catch {
      return NextResponse.json({ message: 'A Google sign-in token is required.' }, { status: 400 });
    }

    if (!googleIdToken || googleIdToken.length > 12000 || !nonce || nonce.length > 256) {
      return NextResponse.json({ message: 'A valid Google sign-in token is required.' }, { status: 401 });
    }
  }

  try {
    const supabase = createClient(supabaseUrl, supabaseAnonKey, {
      auth: {
        autoRefreshToken: false,
        detectSessionInUrl: false,
        persistSession: false,
      },
    });
    const { data, error } = accessToken
      ? await supabase.auth.getUser(accessToken)
      : await supabase.auth.signInWithIdToken({ provider: 'google', token: googleIdToken, nonce });
    const user = data.user;

    if (error || !user) {
      console.error('[auth/google] Google token verification failed:', error?.code, error?.message);
      const message =
        process.env.NODE_ENV !== 'production' && error?.message
          ? `Google sign-in could not be verified: ${error.message}`
          : 'Google sign-in could not be verified. Check the Google account and app OAuth configuration.';
      return NextResponse.json({ message }, { status: 401 });
    }

    const hasGoogleIdentity =
      user.app_metadata?.provider === 'google' ||
      user.identities?.some((identity) => identity.provider === 'google');

    if (!hasGoogleIdentity || !user.email || !user.email_confirmed_at) {
      return NextResponse.json(
        { message: 'A verified Google email address is required.' },
        { status: 403 },
      );
    }

    const fullName =
      (typeof user.user_metadata?.full_name === 'string' && user.user_metadata.full_name) ||
      (typeof user.user_metadata?.name === 'string' && user.user_metadata.name) ||
      user.email.split('@')[0];

    const account = await getOrCreateGoogleAccount({ email: user.email, fullName });
    return setAuthSession(NextResponse.json({ account }), account.id);
  } catch (error) {
    console.error('[auth/google] Unable to complete Google sign-in:', error);
    const message =
      process.env.NODE_ENV !== 'production' && error instanceof Error
        ? `Unable to complete Google sign-in: ${error.message}`
        : 'Unable to complete Google sign-in.';
    return NextResponse.json({ message }, { status: 500 });
  }
}
