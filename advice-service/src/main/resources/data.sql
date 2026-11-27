INSERT INTO conservation_advice (id, food_category, title, description) VALUES
  (1, 'DAIRY', 'Produits laitiers au frais', 'Conservez lait, yaourts et fromages frais entre 2 et 4 degres C dans la zone la plus froide du refrigerateur (jamais dans la porte).'),
  (2, 'MEAT_FISH', 'Viandes et poissons crus', 'Placez-les tout en bas du refrigerateur (0 a 2 degres C) dans une boite hermetique pour eviter tout ecoulement et consommez sous 48h.'),
  (3, 'VEGETABLES_FRUITS', 'Bac a legumes et ethylene', 'Separez les pommes et bananes (emettrices d''ethylene) des legumes verts. Ne lavez les fruits rouges qu''au moment de les manger.'),
  (4, 'COOKED_MEALS', 'Plats cuisines maison', 'Laissez refroidir maximum 1h30 avant mise au frais dans un recipient ferme. Consommez dans les 3 jours.'),
  (5, 'BEVERAGES', 'Jus et boissons ouverts', 'Refermez hermetiquement les briques de jus entamees et consommez-les sous 4 a 5 jours au refrigerateur.'),
  (6, 'OTHER', 'Conservation generale', 'Verifiez l''etiquette du produit, conservez-le au frais entre 2 et 4 degres C et refermez bien l''emballage apres chaque usage.')
ON CONFLICT (id) DO NOTHING;
