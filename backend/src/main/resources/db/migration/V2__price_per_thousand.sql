alter table store_settings rename column price_cents_per_unit to price_cents_per_thousand;
alter table store_settings drop column max_quantity;

alter table store_settings alter column price_cents_per_thousand set default 3200;
alter table store_settings alter column min_quantity set default 500;

update store_settings set price_cents_per_thousand = 3200, min_quantity = 500 where id = 1;
