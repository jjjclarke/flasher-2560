#include <avr/io.h>
#include <util/delay.h>

int main(void)
{
    DDRB |= _BV(PB7);
    while (1)
    {
        PORTB ^= _BV(PB7);
        _delay_ms(100);
    }
}