import type { ButtonHTMLAttributes } from 'react';
import styles from './Button.module.css';

type Variant = 'primary' | 'secondary' | 'danger' | 'ghost';

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant;
}

export default function Button({ variant = 'secondary', className, ...rest }: ButtonProps) {
  return (
    <button
      // A button inside a form defaults to type="submit"; anything that is not explicitly a
      // submit button must say so, or it silently submits the surrounding form.
      type="button"
      {...rest}
      className={`${styles.Button} ${styles[variant]} ${className ?? ''}`}
    />
  );
}
