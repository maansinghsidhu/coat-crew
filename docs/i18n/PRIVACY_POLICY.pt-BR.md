# Política de Privacidade — CoatCrew

**Data de vigência:** 28 de dezembro de 2026  
**Editor:** Northfield Software LTD (`89 Queens Head Road, Birmingham, UK`)  
**Contato:** `maanindersinghsidhu@gmail.com`

## 1. Funcionamento Local e Offline
O CoatCrew armazena seus orçamentos de pintura, medidas de cômodos, configurações de substrato e predefinições de tintas localmente no seu dispositivo usando Room e Jetpack DataStore. Nenhuma conta ou conexão com a internet é necessária para o calculador principal, exportação de CSV ou cronômetro de obra.

## 2. Sincronização em Nuvem e Recursos de IA Opcionais (Pro)
- **Login opcional com o Google:** Se você optar por entrar com o Google nas configurações, seus orçamentos e predefinições são sincronizados exclusivamente sob seu registro privado em nosso banco de dados seguro na nuvem Firestore (`coat-crew` no projeto Firebase `fleet-04-maani`).
- **Avaliador IA por Foto:** Quando você seleciona uma foto usando o seletor de fotos do Android para inspeção Pro por IA, a imagem redimensionada é enviada com segurança para o Firebase AI Logic (`gemini-2.5-flash`) exclusivamente para retornar estimativas estruturadas de demãos e preparação. O CoatCrew nunca lê sua galeria em segundo plano.
- **Google Play Billing:** Assinaturas e desbloqueios vitalícios são processados diretamente pelo Google Play. O CoatCrew não coleta nem armazena números de cartões de pagamento.

## 3. Permissões e Exclusão de Dados
O CoatCrew solicita zero permissões perigosas em tempo de execução (sem localização em segundo plano, sem contatos, sem permissão de câmera). Você pode excluir orçamentos locais a qualquer momento em Orçamentos Salvos, sair da conta nas Configurações ou enviar um e-mail para `maanindersinghsidhu@gmail.com` para solicitar a exclusão de registros na nuvem.