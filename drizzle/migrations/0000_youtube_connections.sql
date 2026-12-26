CREATE TABLE public.youtube_connections (
  user_id uuid PRIMARY KEY,
  refresh_token text NOT NULL,
  channel_title text,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);
GRANT ALL ON public.youtube_connections TO service_role;
ALTER TABLE public.youtube_connections ENABLE ROW LEVEL SECURITY;

CREATE TABLE public.youtube_oauth_states (
  state text PRIMARY KEY,
  user_id uuid NOT NULL,
  redirect_uri text NOT NULL,
  return_to text NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX youtube_oauth_states_user_id_idx ON public.youtube_oauth_states (user_id);
GRANT ALL ON public.youtube_oauth_states TO service_role;
ALTER TABLE public.youtube_oauth_states ENABLE ROW LEVEL SECURITY;