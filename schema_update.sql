-- Jalankan di Supabase SQL Editor (sekali saja).
-- Menambah hak Update dan Delete untuk SERVER (hanya owner).
-- Update/Delete PESAN sudah ada di schema.sql sebelumnya (messages_update, messages_delete).

drop policy if exists "servers_update" on public.servers;
drop policy if exists "servers_delete" on public.servers;

create policy "servers_update" on public.servers for update to authenticated
  using (owner_id = auth.uid()) with check (owner_id = auth.uid());

create policy "servers_delete" on public.servers for delete to authenticated
  using (owner_id = auth.uid());
