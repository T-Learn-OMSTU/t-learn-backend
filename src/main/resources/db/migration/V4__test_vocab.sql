INSERT INTO vocabularies (id, name, words_count)
VALUES (1, 'test vocab', 10);

INSERT INTO words (id, vocabulary_id, word, translation, transcription, part_of_speech) VALUES
(1, 1, 'account', 'счёт (банковский)', '/əˈkaʊnt/', 'NOUN'),
(2, 1, 'balance', 'баланс, остаток на счёте', '/ˈbæləns/', 'NOUN'),
(3, 1, 'deposit', 'депозит, вклад', '/dɪˈpɒzɪt/', 'NOUN'),
(4, 1, 'deposit', 'вносить на счёт, делать вклад', '/dɪˈpɒzɪt/', 'VERB'),
(5, 1, 'withdraw', 'снимать со счёта', '/wɪðˈdrɔː/', 'VERB'),
(6, 1, 'withdrawal', 'снятие средств со счёта', '/wɪðˈdrɔːəl/', 'NOUN'),
(7, 1, 'transfer', 'переводить (деньги)', '/trænsˈfɜːr/', 'VERB'),
(8, 1, 'transfer', 'перевод средств', '/ˈtrænsfɜːr/', 'NOUN'),
(9, 1, 'remittance', 'денежный перевод', '/rɪˈmɪtns/', 'NOUN'),
(10, 1, 'statement', 'банковская выписка', '/ˈsteɪtmənt/', 'NOUN');

SELECT setval(pg_get_serial_sequence('vocabularies', 'id'), (SELECT MAX(id) FROM vocabularies));
SELECT setval(pg_get_serial_sequence('words', 'id'), (SELECT MAX(id) FROM words));
