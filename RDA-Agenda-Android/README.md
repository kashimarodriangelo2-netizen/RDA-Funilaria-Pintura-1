# RDA Agenda (Android)

Aplicativo Android independente, offline e com armazenamento local no próprio aparelho.

## Recursos
- Calendário para escolher o dia.
- Campo de compromisso e anotação livre.
- Horário do compromisso.
- Lembretes na hora, 15/30 minutos antes ou de 1 a 24 horas antes; opção personalizada em horas.
- Alarmes exatos do Android com o aparelho em repouso, sujeitos às permissões do sistema.
- Reprogramação dos lembretes depois de reiniciar o aparelho.
- Dados locais, sem conta e sem sincronização.

## Permissões necessárias
Na primeira utilização, permita notificações. Em Android 12 ou superior, permita também **Alarmes e lembretes / Alarmes exatos** nas configurações do aplicativo. Para o aviso tocar, não deixe o aparelho em modo silencioso/Não Perturbe e permita notificações sonoras para o canal “Alarmes RDA Agenda”.

## Gerar APK
O workflow GitHub Actions **Build RDA Agenda APK** compila o APK de depuração e publica o arquivo como artefato `RDA-Agenda-debug-apk`.
